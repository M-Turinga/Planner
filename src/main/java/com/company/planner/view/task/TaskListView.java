package com.company.planner.view.task;

import com.company.planner.entity.Task;
import com.company.planner.entity.TaskCategory;
import com.company.planner.entity.TaskStatus;
import com.company.planner.service.TaskStatusService;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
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
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.Set;

@Route(value = "tasks", layout = MainView.class)
@ViewController(id = "plan_Task.list")
@ViewDescriptor(path = "task-list-view.xml")
@DialogMode(width = "64em")
public class TaskListView extends StandardListView<Task> {
    @ViewComponent
    private CollectionContainer<Task> tasksDc;
    @ViewComponent
    private CollectionLoader<Task> tasksDl;
    @ViewComponent
    private VerticalLayout tasksContainer;
    @ViewComponent
    private ComboBox<TaskCategory> categoryFilter;
    @ViewComponent
    private ComboBox<TaskStatus> statusFilter;

    @Autowired
    private TaskStatusService taskStatusService;
    @Autowired
    private Notifications notifications;
    @Autowired
    private DataManager dataManager;
    @Autowired
    private DialogWindows dialogWindows;

    private final Set<Task> selectedTasks = new HashSet<>();

    @Subscribe
    public void onInit(final InitEvent event) {
        categoryFilter.setItems(dataManager.load(TaskCategory.class)
                .query("select c from plan_TaskCategory c order by c.name").list());
        categoryFilter.setItemLabelGenerator(TaskCategory::getName);
        statusFilter.setItems(TaskStatus.values());
        statusFilter.setItemLabelGenerator(this::statusLabel);
        statusFilter.setRenderer(new ComponentRenderer<>(this::statusBadge));
        checkAndUpdateTaskStatuses();
        applyFilters();
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshCards();
    }

    @Subscribe(id = "tasksDl", target = Target.DATA_LOADER)
    public void onTasksLoaded(final CollectionLoader.PostLoadEvent<Task> event) {
        refreshCards();
    }

    @Subscribe("categoryFilter")
    public void onCategoryFilterChange(final AbstractField.ComponentValueChangeEvent<ComboBox<TaskCategory>, TaskCategory> event) {
        applyFilters();
    }

    @Subscribe("statusFilter")
    public void onStatusFilterChange(final AbstractField.ComponentValueChangeEvent<ComboBox<TaskStatus>, TaskStatus> event) {
        applyFilters();
    }

    @Subscribe("createTaskButton")
    public void onCreate(final ClickEvent<Button> event) {
        dialogWindows.detail(this, Task.class)
                .newEntity()
                .withAfterCloseListener(close -> reload())
                .open();
    }

    @Subscribe("deleteSelectedButton")
    public void onDelete(final ClickEvent<Button> event) {
        selectedTasks.forEach(dataManager::remove);
        selectedTasks.clear();
        reload();
    }

    @Subscribe("completedButton")
    public void onCompleted(final ClickEvent<Button> event) {
        if (selectedTasks.isEmpty()) {
            notifications.show("Select at least one task");
            return;
        }
        boolean allCompleted = selectedTasks.stream()
                .allMatch(task -> task.getStatus() == TaskStatus.COMPLETED);
        selectedTasks.forEach(task -> {
            task.setStatus(allCompleted
                    ? taskStatusService.calculateStatus(task)
                    : TaskStatus.COMPLETED);
            dataManager.saveWithoutReload(task);
        });
        selectedTasks.clear();
        reload();
    }

    private void applyFilters() {
        tasksDl.setParameter("category", categoryFilter.getValue());
        tasksDl.setParameter("status",
                statusFilter.getValue() == null ? null : statusFilter.getValue().getId());
        tasksDl.load();
        refreshCards();
    }

    private void reload() {
        checkAndUpdateTaskStatuses();
        tasksDl.load();
        refreshCards();
    }

    private void refreshCards() {
        if (tasksContainer == null || tasksDc == null) {
            return;
        }
        tasksContainer.removeAll();
        tasksDc.getItems().forEach(task -> tasksContainer.add(createCard(task)));
    }

    private Div createCard(Task task) {
        Div card = new Div();
        card.addClassName("planner-card");

        Checkbox selected = new Checkbox();
        selected.setValue(selectedTasks.contains(task));
        selected.addValueChangeListener(event -> {
            if (event.getValue()) selectedTasks.add(task);
            else selectedTasks.remove(task);
        });

        Button edit = new Button(VaadinIcon.EDIT.create(), event -> dialogWindows.detail(this, Task.class)
                .editEntity(task)
                .withAfterCloseListener(close -> reload())
                .open());
        edit.setTooltipText("Edit");
        H3 title = new H3(task.getName());
        HorizontalLayout header = new HorizontalLayout(selected, title);
        if (task.getCategory() != null) {
            header.add(new Span(task.getCategory().getName()));
        }
        if (task.getDeadline() != null) {
            header.add(new Span("Deadline: " + task.getDeadline()));
        }
        header.add(edit);
        header.setWidthFull();
        header.setAlignItems(HorizontalLayout.Alignment.CENTER);
        header.expand(title);
        card.add(header);

        if (task.getDescription() != null && !task.getDescription().isBlank()) {
            card.add(descriptionComponent(task.getDescription()));
        }
        Span status = statusBadge(task.getStatus());
        HorizontalLayout footer = new HorizontalLayout(status);
        footer.setWidthFull();
        footer.setJustifyContentMode(HorizontalLayout.JustifyContentMode.END);
        card.add(footer);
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
