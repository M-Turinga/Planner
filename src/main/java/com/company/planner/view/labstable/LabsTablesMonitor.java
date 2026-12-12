package com.company.planner.view.labstable;

import com.company.planner.entity.LabsTable;
import com.company.planner.entity.LabWork;
import com.company.planner.entity.LabWorkFieldValue;
import com.company.planner.entity.LabsTableField;
import com.company.planner.entity.TaskStatus;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.grid.Grid;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Route(value = "labs-tables", layout = MainView.class)
@ViewController(id = "plan_LabsTable.list")
@ViewDescriptor(path = "labs-tables-monitor.xml")
@DialogMode(width = "70em")
public class LabsTablesMonitor extends StandardListView<LabsTable> {
    private static final int PAGE_SIZE = 5;

    @ViewComponent
    private CollectionContainer<LabsTable> labsTablesDc;

    @ViewComponent
    private CollectionLoader<LabsTable> labsTablesDl;

    @ViewComponent
    private VerticalLayout tablesContainer;

    @ViewComponent
    private VerticalLayout statisticsContainer;

    @ViewComponent
    private Span pageIndicator;

    @ViewComponent
    private com.vaadin.flow.component.textfield.TextField subjectSearch;

    @ViewComponent
    private ComboBox<TaskStatus> statusFilter;

    @Autowired
    private DataManager dataManager;

    @Autowired
    private DialogWindows dialogWindows;

    @Autowired
    private Notifications notifications;

    private final Set<LabsTable> selectedTables = new HashSet<>();
    private int currentPage;

    @Subscribe
    public void onInit(InitEvent event) {
        statusFilter.setItems(TaskStatus.IN_PROGRESS, TaskStatus.DEADLINE_DAY,
                TaskStatus.COMPLETED, TaskStatus.EXPIRED);
        statusFilter.setItemLabelGenerator(this::statusLabel);
        statusFilter.setRenderer(new ComponentRenderer<>(this::statusBadge));
        subjectSearch.addValueChangeListener(e -> refreshCards());
        statusFilter.addValueChangeListener(e -> refreshCards());
    }

    @Subscribe
    public void onReady(ReadyEvent event) {
        labsTablesDl.load();
        refreshCards();
    }

    @Subscribe(id = "labsTablesDl", target = Target.DATA_LOADER)
    public void onLabsTablesLoaded(final CollectionLoader.PostLoadEvent<LabsTable> event) {
        refreshCards();
    }

    @Subscribe("createTableButton")
    public void onCreateTable(ClickEvent<Button> event) {
        dialogWindows.detail(this, LabsTable.class)
                .newEntity()
                .withAfterCloseListener(e -> reloadTables())
                .open();
    }

    @Subscribe("removeSelectedButton")
    public void onRemoveSelected(ClickEvent<Button> event) {
        if (selectedTables.isEmpty()) {
            notifications.show("Select at least one table");
            return;
        }
        selectedTables.forEach(dataManager::remove);
        selectedTables.clear();
        reloadTables();
    }

    @Subscribe("previousPageButton")
    public void onPreviousPage(ClickEvent<Button> event) {
        if (currentPage > 0) {
            currentPage--;
            refreshCards();
        }
    }

    @Subscribe("nextPageButton")
    public void onNextPage(ClickEvent<Button> event) {
        if ((currentPage + 1) * PAGE_SIZE < filteredTables().size()) {
            currentPage++;
            refreshCards();
        }
    }

    private void reloadTables() {
        currentPage = 0;
        labsTablesDl.load();
        refreshCards();
    }

    private void refreshCards() {
        if (tablesContainer == null || labsTablesDc == null) {
            return;
        }
        tablesContainer.removeAll();
        List<LabsTable> tables = filteredTables();
        refreshStatistics(tables);
        int totalPages = Math.max(1, (tables.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (currentPage >= totalPages) {
            currentPage = totalPages - 1;
        }
        pageIndicator.setText((currentPage + 1) + " / " + totalPages);
        int from = Math.min(currentPage * PAGE_SIZE, tables.size());
        int to = Math.min(from + PAGE_SIZE, tables.size());
        tables.subList(from, to).forEach(table -> tablesContainer.add(createTableCard(table)));
    }

    private void refreshStatistics(List<LabsTable> tables) {
        if (statisticsContainer == null) {
            return;
        }
        int total = tables.stream()
                .mapToInt(table -> table.getLabWorks().size())
                .sum();
        int completed = tables.stream()
                .flatMap(table -> table.getLabWorks().stream())
                .mapToInt(work -> work.getStatus() == TaskStatus.COMPLETED ? 1 : 0)
                .sum();
        int expired = tables.stream()
                .flatMap(table -> table.getLabWorks().stream())
                .mapToInt(work -> work.getStatus() == TaskStatus.EXPIRED ? 1 : 0)
                .sum();
        int completionPercent = total == 0 ? 0 : completed * 100 / total;

        statisticsContainer.removeAll();
        statisticsContainer.add(new Span(
                "Lab works: " + total
                        + "  |  Completed: " + completed
                        + "  |  Expired: " + expired
                        + "  |  Completion: " + completionPercent + "%"));
    }

    private List<LabsTable> filteredTables() {
        String query = subjectSearch == null || subjectSearch.getValue() == null
                ? "" : subjectSearch.getValue().trim().toLowerCase();
        TaskStatus selectedStatus = statusFilter == null ? null : statusFilter.getValue();

        return labsTablesDc.getItems().stream()
                .filter(table -> query.isEmpty()
                        || table.getName().toLowerCase().contains(query))
                .filter(table -> selectedStatus == null
                        || table.getLabWorks().stream().anyMatch(work -> work.getStatus() == selectedStatus))
                .collect(Collectors.toList());
    }

    private Div createTableCard(LabsTable table) {
        Div card = new Div();
        card.addClassName("labs-table-card");

        Checkbox selected = new Checkbox();
        selected.setValue(selectedTables.contains(table));
        selected.addValueChangeListener(e -> {
            if (e.getValue()) {
                selectedTables.add(table);
            } else {
                selectedTables.remove(table);
            }
        });

        Span subject = new Span(table.getName());
        subject.getStyle().set("font-weight", "bold");
        Button edit = new Button("Edit", e -> dialogWindows.detail(this, LabsTable.class)
                .editEntity(table)
                .withAfterCloseListener(close -> reloadTables())
                .open());
        HorizontalLayout header = new HorizontalLayout(selected, new H3(table.getName()), edit);
        header.setWidthFull();
        header.setAlignItems(HorizontalLayout.Alignment.CENTER);
        card.add(header);

        if (table.getDescription() != null && !table.getDescription().isBlank()) {
            card.add(descriptionComponent(table.getDescription()));
        }

        int total = table.getLabWorks().size();
        int completed = (int) table.getLabWorks().stream()
                .filter(work -> work.getStatus() == TaskStatus.COMPLETED)
                .count();
        int expired = (int) table.getLabWorks().stream()
                .filter(work -> work.getStatus() == TaskStatus.EXPIRED)
                .count();
        int completionPercent = total == 0 ? 0 : completed * 100 / total;
        card.add(new Span("Completed: " + completed + "/" + total
                + " (" + completionPercent + "%)  |  Expired: " + expired));

        Grid<LabWork> grid = new Grid<>();
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        grid.addComponentColumn(this::workNameWithCompletion).setHeader("Lab work");

        for (LabsTableField field : table.getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .sorted(java.util.Comparator.comparing(LabsTableField::getOrderNum))
                .toList()) {
            grid.addComponentColumn(work -> componentCheckbox(work, field))
                    .setHeader(field.getName());
        }
        grid.addColumn(LabWork::getDeadline).setHeader("Deadline");
        grid.addComponentColumn(work -> statusBadge(work.getStatus())).setHeader("Status");
        grid.setItems(table.getLabWorks());
        card.add(grid);
        return card;
    }

    private HorizontalLayout workNameWithCompletion(LabWork work) {
        Checkbox completed = new Checkbox(Boolean.TRUE.equals(work.getCompleted())
                || allFieldsCompleted(work));
        completed.addValueChangeListener(event -> {
            removeOrphanedFieldValues(work);
            work.setCompleted(event.getValue());
            activeFieldValues(work).forEach(value -> value.setCompleted(event.getValue()));
            dataManager.save(work);
            refreshCards();
        });
        return new HorizontalLayout(completed, new Span(work.getName()));
    }

    private Checkbox componentCheckbox(LabWork work, LabsTableField field) {
        LabWorkFieldValue value = work.getFieldValues().stream()
                .filter(item -> item.getField().equals(field))
                .findFirst()
                .orElse(null);
        Checkbox checkbox = new Checkbox(value != null && Boolean.TRUE.equals(value.getCompleted()));
        checkbox.setReadOnly(value == null);
        checkbox.addValueChangeListener(e -> {
            if (value != null) {
                removeOrphanedFieldValues(work);
                value.setCompleted(e.getValue());
                if (!e.getValue()) {
                    work.setCompleted(false);
                } else if (allFieldsCompleted(work)) {
                    work.setCompleted(true);
                }
                dataManager.save(work);
                refreshCards();
            }
        });
        return checkbox;
    }

    private boolean allFieldsCompleted(LabWork work) {
        List<LabsTableField> fields = work.getLabsTable().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .toList();
        return !fields.isEmpty()
                && activeFieldValues(work).size() == fields.size()
                && activeFieldValues(work).stream()
                .allMatch(value -> Boolean.TRUE.equals(value.getCompleted()));
    }

    private List<LabWorkFieldValue> activeFieldValues(LabWork work) {
        Set<UUID> fieldIds = work.getLabsTable().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .map(LabsTableField::getId)
                .collect(Collectors.toSet());
        return work.getFieldValues().stream()
                .filter(value -> value.getField() != null
                        && fieldIds.contains(value.getField().getId()))
                .toList();
    }

    private void removeOrphanedFieldValues(LabWork work) {
        Set<UUID> fieldIds = work.getLabsTable().getFields().stream()
                .map(LabsTableField::getId)
                .collect(Collectors.toSet());
        new ArrayList<>(work.getFieldValues()).stream()
                .filter(value -> value.getField() == null
                        || !fieldIds.contains(value.getField().getId()))
                .forEach(value -> {
                    work.getFieldValues().remove(value);
                });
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

    private String statusLabel(TaskStatus status) {
        return switch (status) {
            case COMPLETED -> "Completed";
            case EXPIRED -> "Expired";
            case DEADLINE_DAY -> "Deadline Day";
            case IN_PROGRESS -> "In progress";
        };
    }
}
