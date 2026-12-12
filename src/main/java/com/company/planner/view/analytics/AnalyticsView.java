package com.company.planner.view.analytics;

import com.company.planner.entity.LabWork;
import com.company.planner.entity.LabsTable;
import com.company.planner.entity.Task;
import com.company.planner.entity.TaskStatus;
import com.company.planner.entity.User;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import io.jmix.core.security.CurrentAuthentication;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Route(value = "analytics", layout = MainView.class)
@ViewController(id = "plan_Analytics")
@ViewDescriptor(path = "analytics-view.xml")
public class AnalyticsView extends StandardView {
    @ViewComponent
    private CollectionContainer<Task> tasksDc;

    @ViewComponent
    private CollectionContainer<LabsTable> labsTablesDc;

    @ViewComponent
    private CollectionLoader<Task> tasksDl;

    @ViewComponent
    private CollectionLoader<LabsTable> labsTablesDl;

    @ViewComponent
    private VerticalLayout analyticsContainer;

    @Autowired
    private CurrentAuthentication currentAuthentication;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        tasksDl.load();
        labsTablesDl.load();
        String username = currentAuthentication.getUser().getUsername();
        Tab tasksTab = new Tab("Tasks");
        Tab labsTab = new Tab("Laboratory works");
        Tabs tabs = new Tabs(tasksTab, labsTab);

        Div content = new Div();
        content.setWidthFull();
        List<Task> userTasks = tasksDc.getItems().stream()
                .filter(task -> belongsToUser(task.getUser(), username)
                        || username.equals(task.getCreatedBy()))
                .toList();
        List<LabsTable> userTables = labsTablesDc.getItems().stream()
                .filter(table -> belongsToUser(table.getUser(), username)
                        || username.equals(table.getCreatedBy()))
                .toList();
        VerticalLayout tasksContent = createTasksContent(userTasks);
        VerticalLayout labsContent = createLabsContent(userTables);
        content.add(tasksContent);

        tabs.addSelectedChangeListener(selected -> {
            content.removeAll();
            content.add(selected.getSelectedTab() == labsTab ? labsContent : tasksContent);
        });

        analyticsContainer.add(tabs, content);
    }

    private boolean belongsToUser(User user, String username) {
        return user != null && username.equals(user.getUsername());
    }

    private VerticalLayout createTasksContent(List<Task> tasks) {
        Map<TaskStatus, Long> statuses = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            statuses.put(status, tasks.stream()
                    .filter(task -> task.getStatus() == status)
                    .count());
        }

        Map<String, Long> categories = tasks.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        task -> task.getCategory() == null
                                ? "Without category"
                                : task.getCategory().getName(),
                        java.util.LinkedHashMap::new,
                        java.util.stream.Collectors.counting()));

        VerticalLayout content = new VerticalLayout();
        content.setWidthFull();
        content.add(createSummaryCards("Tasks", tasks.size(),
                statuses.get(TaskStatus.COMPLETED).intValue()));
        content.add(createChart("Tasks by status", statuses,
                status -> statusLabel(status)));
        content.add(createChart("Tasks by category", categories, Function.identity()));
        return content;
    }

    private VerticalLayout createLabsContent(List<LabsTable> tables) {
        List<LabWork> works = tables.stream()
                .flatMap(table -> table.getLabWorks().stream())
                .toList();
        Map<TaskStatus, Long> statuses = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            statuses.put(status, works.stream()
                    .filter(work -> work.getStatus() == status)
                    .count());
        }

        VerticalLayout content = new VerticalLayout();
        content.setWidthFull();
        content.add(createSummaryCards("Laboratory works", works.size(),
                statuses.get(TaskStatus.COMPLETED).intValue()));
        content.add(createChart("Laboratory works by status", statuses,
                this::statusLabel));
        return content;
    }

    private HorizontalLayout createSummaryCards(String title, int total, int completed) {
        int percent = total == 0 ? 0 : completed * 100 / total;
        HorizontalLayout cards = new HorizontalLayout();
        cards.setWidthFull();
        cards.add(statCard(title, String.valueOf(total)),
                statCard("Completed", completed + " (" + percent + "%)"));
        return cards;
    }

    private <K> Div createChart(String title, Map<K, Long> values,
                                Function<K, String> labelGenerator) {
        long total = values.values().stream().mapToLong(Long::longValue).sum();
        Div chart = new Div();
        chart.addClassName("analytics-card");
        chart.setWidthFull();
        chart.add(new H3(title));

        int[] index = {0};
        values.forEach((key, value) -> {
            HorizontalLayout row = new HorizontalLayout();
            row.setWidthFull();
            row.setAlignItems(HorizontalLayout.Alignment.CENTER);
            row.addClassName("analytics-chart-row");

            Span label = new Span(labelGenerator.apply(key) + ": " + value);
            if (key instanceof TaskStatus status) {
                label.addClassName("status-label");
                label.addClassName("status-" + status.name().toLowerCase());
            }
            label.setWidth("12em");
            label.getStyle().set("white-space", "nowrap");

            Div track = new Div();
            track.addClassName("analytics-bar");
            Div fill = new Div();
            fill.addClassName("analytics-bar-fill");
            fill.getStyle().set("width",
                    (total == 0 ? 0 : value * 100 / total) + "%");
            fill.getStyle().set("background", chartColor(key, index[0]++));
            track.add(fill);
            row.add(label, track);
            row.expand(track);
            chart.add(row);
        });
        return chart;
    }

    private String chartColor(Object key, int index) {
        if (key instanceof TaskStatus status) {
            return switch (status) {
                case COMPLETED -> "#43a047";
                case IN_PROGRESS -> "#1e88e5";
                case DEADLINE_DAY -> "#fb8c00";
                case EXPIRED -> "#e53935";
            };
        }
        String[] palette = {"#1e88e5", "#8e24aa", "#00897b", "#f4511e", "#6d4c41", "#546e7a"};
        return palette[index % palette.length];
    }

    private Div statCard(String title, String value) {
        Div card = new Div();
        card.addClassName("analytics-stat-card");
        card.add(new Span(title), new H3(value));
        return card;
    }

    private String statusLabel(TaskStatus status) {
        return switch (status) {
            case COMPLETED -> "Completed";
            case EXPIRED -> "Expired";
            case DEADLINE_DAY -> "Deadline Day";
            case IN_PROGRESS -> "In progress";
        };
    }
}
