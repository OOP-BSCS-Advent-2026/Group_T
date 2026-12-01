package com.pms.pms.views;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;

@Route("")
@RouteAlias("home")
@PageTitle("Home Page")
public class HomeView extends VerticalLayout{
    public HomeView() {
        add(new H1("Hello World test"));
    }
}
