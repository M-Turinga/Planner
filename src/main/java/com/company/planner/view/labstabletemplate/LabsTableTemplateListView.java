package com.company.planner.view.labstabletemplate;

import com.company.planner.entity.LabsTable;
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

@Route(value = "labs-table-templates", layout = MainView.class)
@ViewController(id = "plan_LabsTableTemplate.list")
@ViewDescriptor(path = "labs-table-template-list-view.xml")
@DialogMode(width = "70em")
public class LabsTableTemplateListView extends StandardListView<LabsTable> {
    @ViewComponent
    private CollectionContainer<LabsTable> templatesDc;

    @ViewComponent
    private CollectionLoader<LabsTable> templatesDl;

    @ViewComponent
    private VerticalLayout templatesContainer;

    @Autowired
    private DialogWindows dialogWindows;

    @Autowired
    private DataManager dataManager;

    private final Set<LabsTable> selectedTemplates = new HashSet<>();

    @Subscribe
    public void onReady(final ReadyEvent event) {
        templatesDl.load();
        refreshCards();
    }

    @Subscribe(id = "templatesDl", target = Target.DATA_LOADER)
    public void onTemplatesLoaded(final CollectionLoader.PostLoadEvent<LabsTable> event) {
        refreshCards();
    }

    @Subscribe("createTemplateButton")
    public void onCreateTemplate(final ClickEvent<Button> event) {
        dialogWindows.detail(this, LabsTable.class)
                .withViewId("plan_LabsTableTemplate.detail")
                .newEntity()
                .withAfterCloseListener(close -> reloadTemplates())
                .open();
    }

    @Subscribe("deleteSelectedButton")
    public void onDeleteSelected(final ClickEvent<Button> event) {
        selectedTemplates.forEach(dataManager::remove);
        selectedTemplates.clear();
        reloadTemplates();
    }

    private void reloadTemplates() {
        templatesDl.load();
        refreshCards();
    }

    private void refreshCards() {
        if (templatesContainer == null || templatesDc == null) {
            return;
        }
        templatesContainer.removeAll();
        templatesDc.getItems().forEach(template -> templatesContainer.add(createCard(template)));
    }

    private Div createCard(LabsTable template) {
        Div card = new Div();
        card.addClassName("labs-table-card");

        Checkbox selected = new Checkbox();
        selected.setValue(selectedTemplates.contains(template));
        selected.addValueChangeListener(event -> {
            if (event.getValue()) {
                selectedTemplates.add(template);
            } else {
                selectedTemplates.remove(template);
            }
        });

        Button edit = new Button("Edit", event -> dialogWindows.detail(this, LabsTable.class)
                .withViewId("plan_LabsTableTemplate.detail")
                .editEntity(template)
                .withAfterCloseListener(close -> reloadTemplates())
                .open());

        HorizontalLayout header = new HorizontalLayout(selected, new H3(template.getName()), edit);
        header.setWidthFull();
        header.setAlignItems(HorizontalLayout.Alignment.CENTER);
        card.add(header);

        String fields = template.getFields().stream()
                .filter(field -> !Boolean.TRUE.equals(field.getDeleted()))
                .sorted(java.util.Comparator.comparing(field -> field.getOrderNum()))
                .map(field -> field.getName())
                .reduce((first, second) -> first + ", " + second)
                .orElse("No fields");
        card.add(new Span("Fields: " + fields));
        return card;
    }
}
