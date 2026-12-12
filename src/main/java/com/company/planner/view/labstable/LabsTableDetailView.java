package com.company.planner.view.labstable;

import com.company.planner.entity.LabsTable;
import com.company.planner.entity.LabsTableField;
import com.company.planner.entity.LabWork;
import com.company.planner.entity.LabWorkFieldValue;
import com.company.planner.entity.User;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.router.Route;
import io.jmix.core.DataManager;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.model.DataContext;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Route(value = "labs-tables/:id", layout = MainView.class)
@ViewController(id = "plan_LabsTable.detail")
@ViewDescriptor(path = "labs-table-detail-view.xml")
@EditedEntityContainer("labsTableDc")
public class LabsTableDetailView extends StandardDetailView<LabsTable> {
    @Autowired
    private CurrentAuthentication currentAuthentication;

    @Autowired
    private DataManager dataManager;

    @ViewComponent
    private DataContext dataContext;

    @ViewComponent
    private ComboBox<LabsTable> templateSelector;

    @ViewComponent
    private VerticalLayout fieldsContainer;

    @ViewComponent
    private VerticalLayout labWorksContainer;

    @Subscribe
    public void onInitEntity(final InitEntityEvent<LabsTable> event) {
        if (event.getEntity().getUser() == null) {
            event.getEntity().setUser((User) currentAuthentication.getUser());
        }
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        templateSelector.setItems(dataManager.load(LabsTable.class)
                .query("select distinct e from plan_LabsTable e left join fetch e.fields where e.template = true order by e.name")
                .list());
        templateSelector.setItemLabelGenerator(LabsTable::getName);
        refreshEditor();
    }

    @Subscribe("applyTemplateButton")
    public void onApplyTemplate(final ClickEvent<Button> event) {
        LabsTable template = templateSelector.getValue();
        if (template == null) {
            return;
        }

        getEditedEntity().getFields().forEach(field -> field.setDeleted(true));
        removeOrphanedFieldValues();

        int order = 0;
        for (LabsTableField templateField : template.getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .sorted(Comparator.comparing(LabsTableField::getOrderNum))
                .toList()) {
            LabsTableField field = dataContext.create(LabsTableField.class);
            field.setLabsTable(getEditedEntity());
            field.setName(templateField.getName());
            field.setOrderNum(order++);
            field.setDeleted(false);
            getEditedEntity().getFields().add(field);
            getEditedEntity().getLabWorks().forEach(work -> addValueIfMissing(work, field));
        }
        refreshEditor();
    }

    @Subscribe("addFieldButton")
    public void onAddField(final ClickEvent<Button> event) {
        LabsTable table = getEditedEntity();
        LabsTableField field = dataContext.create(LabsTableField.class);
        field.setLabsTable(table);
        field.setName("New field");
        table.getFields().forEach(existing -> existing.setOrderNum(existing.getOrderNum() + 1));
        field.setOrderNum(0);
        table.getFields().add(0, field);

        for (LabWork work : table.getLabWorks()) {
            addValueIfMissing(work, field);
        }
        refreshEditor();
    }

    @Subscribe("addLabWorkButton")
    public void onAddLabWork(final ClickEvent<Button> event) {
        LabsTable table = getEditedEntity();
        LabWork work = dataContext.create(LabWork.class);
        work.setLabsTable(table);
        work.setName("New lab work");
        table.getLabWorks().add(work);
        table.getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .forEach(field -> addValueIfMissing(work, field));
        refreshEditor();
    }

    private void refreshEditor() {
        if (fieldsContainer == null || labWorksContainer == null) {
            return;
        }
        removeOrphanedFieldValues();
        fieldsContainer.removeAll();
        labWorksContainer.removeAll();

        getEditedEntity().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .sorted(Comparator.comparing(LabsTableField::getOrderNum))
                .forEach(field -> fieldsContainer.add(createFieldEditor(field)));
        getEditedEntity().getLabWorks().forEach(work -> labWorksContainer.add(createLabWorkEditor(work)));
    }

    private HorizontalLayout createFieldEditor(LabsTableField field) {
        TextField name = new TextField();
        name.setValue(field.getName() == null ? "" : field.getName());
        name.setPlaceholder("Field name");
        name.setWidth("20em");
        name.addValueChangeListener(event -> field.setName(event.getValue()));

        Button remove = new Button("Remove", event -> {
            getEditedEntity().getLabWorks().forEach(work -> {
                List<LabWorkFieldValue> values = new ArrayList<>(work.getFieldValues());
                values.stream()
                        .filter(value -> sameEntity(value.getField(), field))
                        .forEach(value -> {
                            work.getFieldValues().remove(value);
                        });
            });
            // Keep the entity in the managed graph, but hide it permanently.
            // This prevents a later LabWork save from restoring the field.
            field.setDeleted(true);
            normalizeFieldOrder();
            refreshEditor();
        });
        return new HorizontalLayout(name, remove);
    }

    private VerticalLayout createLabWorkEditor(LabWork work) {
        TextField name = new TextField("Lab work");
        name.setValue(work.getName() == null ? "" : work.getName());
        name.setWidth("20em");
        name.addValueChangeListener(event -> work.setName(event.getValue()));

        DatePicker deadline = new DatePicker("Deadline");
        deadline.setValue(work.getDeadline());
        deadline.addValueChangeListener(event -> work.setDeadline(event.getValue()));

        Checkbox completed = new Checkbox("Completed", Boolean.TRUE.equals(work.getCompleted()));
        completed.addValueChangeListener(event -> {
            work.setCompleted(event.getValue());
            work.getFieldValues().forEach(value -> value.setCompleted(event.getValue()));
            refreshEditor();
        });

        HorizontalLayout header = new HorizontalLayout(completed, name, deadline);
        header.setAlignItems(HorizontalLayout.Alignment.END);

        VerticalLayout values = new VerticalLayout();
        values.setPadding(false);
        getEditedEntity().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .sorted(Comparator.comparing(LabsTableField::getOrderNum))
                .forEach(field -> {
                    LabWorkFieldValue value = addValueIfMissing(work, field);
                    Checkbox checkbox = new Checkbox(field.getName(), value.getCompleted());
                    checkbox.addValueChangeListener(event -> {
                        value.setCompleted(event.getValue());
                        if (!event.getValue()) {
                            work.setCompleted(false);
                        } else if (allFieldsCompleted(work)) {
                            work.setCompleted(true);
                        }
                    });
                    values.add(checkbox);
                });

        Button remove = new Button("Remove lab work", event -> {
            getEditedEntity().getLabWorks().remove(work);
            refreshEditor();
        });
        VerticalLayout result = new VerticalLayout(new Span("Lab work"), header, values, remove);
        result.setPadding(true);
        result.getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
        result.getStyle().set("border-radius", "var(--lumo-border-radius-m)");
        return result;
    }

    private LabWorkFieldValue addValueIfMissing(LabWork work, LabsTableField field) {
        return work.getFieldValues().stream()
                .filter(value -> sameEntity(value.getField(), field))
                .findFirst()
                .orElseGet(() -> {
                    LabWorkFieldValue value = dataContext.create(LabWorkFieldValue.class);
                    value.setLabWork(work);
                    value.setField(field);
                    value.setCompleted(Boolean.TRUE.equals(work.getCompleted())
                            || allFieldsCompleted(work));
                    work.getFieldValues().add(value);
                    return value;
                });
    }

    private void normalizeFieldOrder() {
        List<LabsTableField> fields = new ArrayList<>(getEditedEntity().getFields());
        for (int i = 0; i < fields.size(); i++) {
            fields.get(i).setOrderNum(i);
        }
    }

    private void removeOrphanedFieldValues() {
        Set<UUID> fieldIds = new HashSet<>();
        getEditedEntity().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .forEach(field -> fieldIds.add(field.getId()));

        getEditedEntity().getLabWorks().forEach(work -> {
            List<LabWorkFieldValue> values = new ArrayList<>(work.getFieldValues());
            values.stream()
                    .filter(value -> value.getField() == null
                            || !fieldIds.contains(value.getField().getId()))
                    .forEach(value -> {
                        work.getFieldValues().remove(value);
                    });
        });
    }

    private boolean sameEntity(LabsTableField first, LabsTableField second) {
        return first == second
                || first != null && second != null
                && first.getId() != null && first.getId().equals(second.getId());
    }

    private boolean allFieldsCompleted(LabWork work) {
        long activeFieldCount = getEditedEntity().getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .count();
        return activeFieldCount > 0
                && work.getFieldValues().size() == activeFieldCount
                && work.getFieldValues().stream()
                .allMatch(value -> Boolean.TRUE.equals(value.getCompleted()));
    }
}
