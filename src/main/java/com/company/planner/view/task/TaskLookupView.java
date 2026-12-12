package com.company.planner.view.task;

import com.company.planner.entity.Task;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;

@Route(value = "task-lookup", layout = MainView.class)
@ViewController(id = "plan_TaskLookup.list")
@ViewDescriptor(path = "task-lookup-view.xml")
@LookupComponent("tasksLookupDataGrid")
@DialogMode(width = "64em")
public class TaskLookupView extends StandardListView<Task> {
    @ViewComponent
    private io.jmix.flowui.component.grid.DataGrid<Task> tasksLookupDataGrid;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        Grid.Column<Task> statusColumn = tasksLookupDataGrid.getColumnByKey("status");
        if (statusColumn != null) {
            statusColumn.setRenderer(new ComponentRenderer<>(task -> {
                Span badge = new Span(task.getStatusDisplay());
                badge.addClassName("status-badge");
                if (task.getStatus() != null) {
                    badge.addClassName("status-" + task.getStatus().name().toLowerCase());
                }
                return badge;
            }));
        }
    }
}
