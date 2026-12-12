package com.company.planner.view.taskcategory;

import com.company.planner.entity.TaskCategory;
import com.company.planner.entity.Task;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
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

@Route(value = "task-categories", layout = MainView.class)
@ViewController(id = "plan_TaskCategory.list")
@ViewDescriptor(path = "task-category-list-view.xml")
@DialogMode(width = "64em")
public class TaskCategoryListView extends StandardListView<TaskCategory> {
    @ViewComponent private CollectionContainer<TaskCategory> categoriesDc;
    @ViewComponent private CollectionLoader<TaskCategory> categoriesDl;
    @ViewComponent private VerticalLayout categoriesContainer;
    @Autowired private DialogWindows dialogWindows;
    @Autowired private DataManager dataManager;
    private final Set<TaskCategory> selected = new HashSet<>();

    @Subscribe
    public void onReady(ReadyEvent event) {
        categoriesDl.load();
        refreshCards();
    }

    @Subscribe(id = "categoriesDl", target = Target.DATA_LOADER)
    public void onCategoriesLoaded(final CollectionLoader.PostLoadEvent<TaskCategory> event) {
        refreshCards();
    }

    @Subscribe("createButton")
    public void onCreate(ClickEvent<Button> event) {
        dialogWindows.detail(this, TaskCategory.class).newEntity()
                .withAfterCloseListener(close -> reload()).open();
    }

    @Subscribe("deleteSelectedButton")
    public void onDelete(ClickEvent<Button> event) {
        selected.forEach(category -> {
            dataManager.load(Task.class)
                    .query("select t from plan_Task t where t.category = :category")
                    .parameter("category", category)
                    .list()
                    .forEach(task -> {
                        task.setCategory(null);
                        dataManager.save(task);
                    });
            dataManager.remove(category);
        });
        selected.clear();
        reload();
    }

    private void reload() { categoriesDl.load(); refreshCards(); }

    private void refreshCards() {
        categoriesContainer.removeAll();
        categoriesDc.getItems().forEach(category -> {
            Div card = new Div();
            card.addClassName("planner-card");
            card.addClassName("category-card");
            Checkbox checkbox = new Checkbox();
            checkbox.setValue(selected.contains(category));
            checkbox.addValueChangeListener(e -> {
                if (e.getValue()) selected.add(category); else selected.remove(category);
            });
            Button edit = new Button("Edit", e -> dialogWindows.detail(this, TaskCategory.class)
                    .editEntity(category).withAfterCloseListener(close -> reload()).open());
            card.add(new HorizontalLayout(checkbox, new H3(category.getName()), edit));
            categoriesContainer.add(card);
        });
    }
}
