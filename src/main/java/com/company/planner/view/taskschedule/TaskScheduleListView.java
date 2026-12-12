package com.company.planner.view.taskschedule;

import com.company.planner.entity.TaskSchedule;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.flowui.DialogWindows;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.Set;

@Route(value = "task-schedules", layout = MainView.class)
@ViewController(id = "plan_TaskSchedule.list")
@ViewDescriptor(path = "task-schedule-list-view.xml")
@DialogMode(width = "64em")
public class TaskScheduleListView extends StandardListView<TaskSchedule> {
    @ViewComponent private CollectionContainer<TaskSchedule> schedulesDc;
    @ViewComponent private CollectionLoader<TaskSchedule> schedulesDl;
    @ViewComponent private VerticalLayout schedulesContainer;
    @Autowired private DialogWindows dialogWindows;
    @Autowired private DataManager dataManager;
    private final Set<TaskSchedule> selected = new HashSet<>();

    @Subscribe
    public void onReady(ReadyEvent event) {
        schedulesDl.load();
        refreshCards();
    }

    @Subscribe(id = "schedulesDl", target = Target.DATA_LOADER)
    public void onSchedulesLoaded(final CollectionLoader.PostLoadEvent<TaskSchedule> event) {
        refreshCards();
    }

    @Subscribe("createButton")
    public void onCreate(ClickEvent<Button> event) {
        dialogWindows.detail(this, TaskSchedule.class).newEntity()
                .withAfterCloseListener(close -> reload()).open();
    }

    @Subscribe("deleteSelectedButton")
    public void onDelete(ClickEvent<Button> event) {
        selected.forEach(dataManager::remove);
        selected.clear();
        reload();
    }

    private void reload() { schedulesDl.load(); refreshCards(); }

    private void refreshCards() {
        schedulesContainer.removeAll();
        schedulesDc.getItems().forEach(schedule -> {
            Div card = new Div();
            card.addClassName("planner-card");
            Checkbox selectedBox = new Checkbox();
            selectedBox.setValue(selected.contains(schedule));
            selectedBox.addValueChangeListener(e -> {
                if (e.getValue()) selected.add(schedule); else selected.remove(schedule);
            });
            Button edit = new Button("Edit", e -> dialogWindows.detail(this, TaskSchedule.class)
                    .editEntity(schedule).withAfterCloseListener(close -> reload()).open());
            HorizontalLayout header = new HorizontalLayout(selectedBox,
                    new H3(schedule.getTask() == null ? "Schedule" : schedule.getTask().getName()), edit);
            header.setWidthFull();
            card.add(header);
            card.add(new Span("Plan date: " + schedule.getPlanDate()));
            card.add(new Span("Completed: " + Boolean.TRUE.equals(schedule.getIsCompleted())));
            card.add(new Span("Order: " + (schedule.getOrderNum() == null ? "—" : schedule.getOrderNum())));
            schedulesContainer.add(card);
        });
    }
}
