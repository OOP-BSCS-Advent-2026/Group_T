package com.pms.pms.views;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;

@Route("/property/:id")
public class PropertyView extends VerticalLayout implements HasUrlParameter<String> {
    private final Span id = new Span();

    public PropertyView() {
        add(new H1("Property Page"));
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        id.setText("Viewing Project ID: " + parameter);
    }
}
