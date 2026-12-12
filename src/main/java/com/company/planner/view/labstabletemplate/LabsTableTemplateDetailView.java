package com.company.planner.view.labstabletemplate;

import com.company.planner.entity.LabsTable;
import com.company.planner.entity.LabsTableField;
import com.company.planner.entity.User;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import io.jmix.core.security.CurrentAuthentication;
import io.jmix.flowui.model.DataContext;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Comparator;

@Route(value = "labs-table-templates/:id", layout = MainView.class)
@ViewController(id = "plan_LabsTableTemplate.detail")
@ViewDescriptor(path = "labs-table-template-detail-view.xml")
@EditedEntityContainer("templateDc")
public class LabsTableTemplateDetailView extends StandardDetailView<LabsTable> {
    @Autowired
    private CurrentAuthentication currentAuthentication;

    @ViewComponent
    private DataContext dataContext;

    @ViewComponent
    private VerticalLayout fieldsContainer;

    @Subscribe
    public void onInitEntity(final InitEntityEvent<LabsTable> event) {
        if (event.getEntity().getUser() == null) {
            event.getEntity().setUser((User) currentAuthentication.getUser());
        }
        event.getEntity().setTemplate(true);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshFields();
    }

    @Subscribe("addFieldButton")
    public void onAddField(final ClickEvent<Button> event) {
        LabsTable template = getEditedEntity();
        LabsTableField field = dataContext.create(LabsTableField.class);
        field.setLabsTable(template);
        field.setName("New field");
        template.getFields().forEach(item -> item.setOrderNum(item.getOrderNum() + 1));
        field.setOrderNum(0);
        template.getFields().add(0, field);
        refreshFields();
    }

    private void refreshFields() {
        if (fieldsContainer == null) {
            return;
        }
        fieldsContainer.removeAll();
        getEditedEntity().getFields().stream()
                .sorted(Comparator.comparing(LabsTableField::getOrderNum))
                .forEach(field -> fieldsContainer.add(createFieldEditor(field)));
    }

    private HorizontalLayout createFieldEditor(LabsTableField field) {
        TextField name = new TextField();
        name.setValue(field.getName() == null ? "" : field.getName());
        name.setPlaceholder("Field name");
        name.setWidth("20em");
        name.addValueChangeListener(event -> field.setName(event.getValue()));

        Button remove = new Button("Remove", event -> {
            getEditedEntity().getFields().remove(field);
            normalizeOrder();
            refreshFields();
        });
        return new HorizontalLayout(name, remove);
    }

    private void normalizeOrder() {
        int order = 0;
        for (LabsTableField field : getEditedEntity().getFields()) {
            field.setOrderNum(order++);
        }
    }
}
