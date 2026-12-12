package com.company.planner.view.dayplan;

import com.company.planner.entity.Task;
import com.company.planner.entity.TaskCategory;
import com.company.planner.entity.TaskSchedule;
import com.company.planner.entity.TaskStatus;
import com.company.planner.service.TaskStatusService;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.flowui.DialogWindows;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

@Route(value = "day-plan", layout = MainView.class)
@ViewController(id = "plan_DayPlan")
@ViewDescriptor(path = "day-plan.xml")
public class DayPlan extends StandardView {
    @Autowired private Notifications notifications;
    @Autowired private DataManager dataManager;
    @Autowired private DialogWindows dialogWindows;
    @Autowired private TaskStatusService taskStatusService;

    @ViewComponent private ComboBox<TaskCategory> categoryFilter;
    @ViewComponent private ComboBox<TaskStatus> statusFilter;
    @ViewComponent private CollectionContainer<TaskSchedule> taskSchedulesDc;
    @ViewComponent private CollectionLoader<TaskSchedule> taskSchedulesDl;
    @ViewComponent private DatePicker currentDateField;
    @ViewComponent private VerticalLayout schedulesContainer;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshCards();
    }

    @Subscribe(id = "taskSchedulesDl", target = Target.DATA_LOADER)
    public void onSchedulesLoaded(final CollectionLoader.PostLoadEvent<TaskSchedule> event) {
        refreshCards();
    }

    @Subscribe
    public void onInit(final InitEvent event) {
        currentDateField.setValue(LocalDate.now());
        categoryFilter.setItems(dataManager.load(TaskCategory.class)
                .query("select c from plan_TaskCategory c order by c.name").list());
        categoryFilter.setItemLabelGenerator(TaskCategory::getName);
        statusFilter.setItems(TaskStatus.values());
        statusFilter.setItemLabelGenerator(this::statusLabel);
        statusFilter.setRenderer(new ComponentRenderer<>(this::statusBadge));
        checkAndUpdateTaskStatuses();
        applyFilters();
    }

    @Subscribe(id = "prevDayBtn", subject = "clickListener")
    public void onPreviousDay(final ClickEvent<JmixButton> event) {
        currentDateField.setValue(currentDateField.getValue().minusDays(1));
        applyFilters();
    }

    @Subscribe(id = "nextDayBtn", subject = "clickListener")
    public void onNextDay(final ClickEvent<JmixButton> event) {
        currentDateField.setValue(currentDateField.getValue().plusDays(1));
        applyFilters();
    }

    @Subscribe(id = "todayBtn", subject = "clickListener")
    public void onToday(final ClickEvent<JmixButton> event) {
        currentDateField.setValue(LocalDate.now());
        applyFilters();
    }

    @Subscribe(id = "addTaskBtn", subject = "clickListener")
    public void onAddTask(final ClickEvent<JmixButton> event) {
        dialogWindows.lookup(this, Task.class)
                .withViewId("plan_TaskLookup.list")
                .withSelectHandler(tasks -> {
                    int added = 0;
                    for (Task task : tasks) {
                        if (addTaskToSchedule(task)) {
                            added++;
                        }
                    }
                    if (added > 0) {
                        notifications.show(added + " task(s) have been added");
                    }
                })
                .open();
    }

    @Subscribe("currentDateField")
    public void onDateChanged(final AbstractField.ComponentValueChangeEvent<DatePicker, LocalDate> event) {
        if (event.getValue() != null) {
            applyFilters();
        }
    }

    @Subscribe("categoryFilter")
    public void onCategoryFilterChange(final AbstractField.ComponentValueChangeEvent<ComboBox<TaskCategory>, TaskCategory> event) {
        applyFilters();
    }

    @Subscribe("statusFilter")
    public void onStatusFilterChange(final AbstractField.ComponentValueChangeEvent<ComboBox<TaskStatus>, TaskStatus> event) {
        applyFilters();
    }

    private void applyFilters() {
        taskSchedulesDl.setParameter("selectedDate", currentDateField.getValue());
        taskSchedulesDl.setParameter("category", categoryFilter.getValue());
        taskSchedulesDl.setParameter("status",
                statusFilter.getValue() == null ? null : statusFilter.getValue().getId());
        taskSchedulesDl.load();
        refreshCards();
    }

    private void refreshCards() {
        if (schedulesContainer == null || taskSchedulesDc == null) {
            return;
        }
        schedulesContainer.removeAll();
        taskSchedulesDc.getItems().forEach(schedule -> schedulesContainer.add(createCard(schedule)));
    }

    private Div createCard(TaskSchedule schedule) {
        Task task = schedule.getTask();
        Div card = new Div();
        card.addClassName("planner-card");

        Checkbox completed = new Checkbox(Boolean.TRUE.equals(schedule.getIsCompleted()));
        completed.addValueChangeListener(event -> {
            schedule.setIsCompleted(event.getValue());
            if (task != null) {
                task.setStatus(event.getValue()
                        ? TaskStatus.COMPLETED
                        : taskStatusService.calculateStatus(task));
                dataManager.saveWithoutReload(task);
            }
            dataManager.saveWithoutReload(schedule);
            refreshCards();
        });

        Button edit = new Button(VaadinIcon.EDIT.create(), event -> {
            if (task != null) {
                dialogWindows.detail(this, Task.class)
                        .editEntity(task)
                        .withAfterCloseListener(close -> applyFilters())
                        .open();
            }
        });
        edit.setTooltipText("Edit");
        Button remove = new Button(VaadinIcon.TRASH.create(), event -> {
            dataManager.remove(schedule);
            applyFilters();
            notifications.show("Task removed from schedule");
        });
        remove.setTooltipText("Remove from schedule");

        H3 title = new H3(task == null ? "Task" : task.getName());
        HorizontalLayout header = new HorizontalLayout(completed, title);
        if (task != null && task.getCategory() != null) {
            header.add(new Span(task.getCategory().getName()));
        }
        if (task != null && task.getDeadline() != null) {
            header.add(new Span("Deadline: " + task.getDeadline()));
        }
        header.add(edit, remove);
        header.setWidthFull();
        header.setAlignItems(HorizontalLayout.Alignment.CENTER);
        header.expand(title);
        card.add(header);

        if (task != null) {
            if (task.getDescription() != null && !task.getDescription().isBlank()) {
                card.add(descriptionComponent(task.getDescription()));
            }
            Span status = statusBadge(task.getStatus());
            HorizontalLayout footer = new HorizontalLayout(status);
            footer.setWidthFull();
            footer.setJustifyContentMode(HorizontalLayout.JustifyContentMode.END);
            card.add(footer);
        }
        return card;
    }

    private Span statusBadge(TaskStatus status) {
        Span badge = new Span(statusLabel(status));
        badge.addClassName("status-badge");
        if (status != null) {
            badge.addClassName("status-" + status.name().toLowerCase());
        }
        return badge;
    }

    private Component descriptionComponent(String description) {
        Details details = new Details("Description", new Span(description));
        details.addClassName("card-description-details");
        return details;
    }

    private boolean addTaskToSchedule(Task task) {
        LocalDate date = currentDateField.getValue();
        boolean exists = taskSchedulesDc.getItems().stream()
                .anyMatch(schedule -> schedule.getTask().equals(task)
                        && schedule.getPlanDate().equals(date));
        if (exists) {
            notifications.show("This task has already been added on " + date);
            return false;
        }

        taskStatusService.updateTaskStatus(task);
        TaskSchedule schedule = dataManager.create(TaskSchedule.class);
        schedule.setTask(task);
        schedule.setPlanDate(date);
        schedule.setIsCompleted(false);
        if (task.getStatus() == null || task.getStatus() == TaskStatus.COMPLETED) {
            task.setStatus(TaskStatus.IN_PROGRESS);
            dataManager.saveWithoutReload(task);
        }
        int maxOrder = taskSchedulesDc.getItems().stream()
                .mapToInt(item -> item.getOrderNum() == null ? 0 : item.getOrderNum())
                .max().orElse(0);
        schedule.setOrderNum(maxOrder + 1);
        dataManager.saveWithoutReload(schedule);
        applyFilters();
        return true;
    }

    private void checkAndUpdateTaskStatuses() {
        int updated = taskStatusService.updateAllTasksStatuses();
        if (updated > 0) {
            notifications.show(updated + " task status(es) have been auto-updated");
        }
    }

    private String statusLabel(TaskStatus status) {
        if (status == null) return "—";
        return switch (status) {
            case IN_PROGRESS -> "In Progress";
            case COMPLETED -> "Completed";
            case EXPIRED -> "Expired";
            case DEADLINE_DAY -> "Deadline Day";
        };
    }
}
