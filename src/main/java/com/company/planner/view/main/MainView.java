package com.company.planner.view.main;

import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.component.main.JmixListMenu;
import io.jmix.flowui.component.usermenu.UserMenu;
import io.jmix.flowui.kit.component.usermenu.JmixUserMenu;
import io.jmix.flowui.app.main.StandardMainView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;

@Route("")
@ViewController(id = "plan_MainView")
@ViewDescriptor(path = "main-view.xml")
@Uses(DrawerToggle.class)
@Uses(DataGrid.class)
@Uses(JmixListMenu.class)
@Uses(UserMenu.class)
@Uses(JmixUserMenu.class)
@JsModule("@vaadin/grid/src/vaadin-grid.js")
public class MainView extends StandardMainView {
}
