package com.company.planner.view.task;

import com.company.planner.entity.Task;
import com.company.planner.entity.TaskStatus;
import com.company.planner.entity.User;
import com.company.planner.service.TaskStatusService;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.textfield.TextArea;
import org.springframework.beans.factory.annotation.Autowired;


@Route(value = "tasks/:id", layout = MainView.class)
@ViewController(id = "plan_Task.detail")
@ViewDescriptor(path = "task-detail-view.xml")
@EditedEntityContainer("taskDc")
@DialogMode(width = "50em", height = "AUTO")
@Uses(EntityComboBox.class)
@Uses(TextArea.class)
@Uses(DatePicker.class)
public class TaskDetailView extends StandardDetailView<Task> {

    @Autowired
    private CurrentAuthentication currentAuthentication;

    @Autowired
    private TaskStatusService taskStatusService;

    @Subscribe
    public void onBeforeSave(BeforeSaveEvent event) {
        Task task = getEditedEntity();
        if (task.getStatus() != TaskStatus.COMPLETED) {
            task.setStatus(taskStatusService.calculateStatus(task));
        }
    }

    @Subscribe
    public void onInitEntity(final InitEntityEvent<Task> event) {
        Task task = event.getEntity();
        if (task.getUser() == null) {
            task.setUser((User) currentAuthentication.getUser());
        }
    }
}
