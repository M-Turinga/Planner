package com.company.planner.view.user;

import com.company.planner.entity.User;
import com.company.planner.view.main.MainView;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.view.*;

@Route(value = "users", layout = MainView.class)
@ViewController(id = "plan_User.list")
@ViewDescriptor(path = "user-list-view.xml")
@LookupComponent("usersDataGrid")
@DialogMode(width = "64em")
@Uses(DataGrid.class)
@JsModule("@vaadin/grid/src/vaadin-grid.js")
public class UserListView extends StandardListView<User> {
}
