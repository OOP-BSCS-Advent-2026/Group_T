package com.pms.pms.views;

import com.pms.pms.data.PropertyRepository;
import com.pms.pms.utils.PropertyStorageException;
import com.pms.pms.entities.Property;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.RouterLink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Route("")
@RouteAlias("home")
@PageTitle("Properties")
public class HomeView extends VerticalLayout {
    private static final Logger LOG = LoggerFactory.getLogger(HomeView.class);
    private final Grid<Property> grid = new Grid<>();
    private final Span status = new Span();

    public HomeView(PropertyRepository repository) {
        Button addProperty = new Button("Add property",
                event -> getUI().ifPresent(ui -> ui.navigate(PropertyView.class, "new")));
        addProperty.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button reload = new Button("Refresh", event -> load(repository));

        grid.addComponentColumn(property -> new RouterLink(
                        property.getName(), PropertyView.class, property.getId().toString()))
                .setHeader("Name").setAutoWidth(true);
        grid.addColumn(Property::getAddress).setHeader("Address").setAutoWidth(true);
        grid.addColumn(Property::typeLabel).setHeader("Type").setAutoWidth(true);
        grid.addColumn(Property::describeSpace).setHeader("Space").setAutoWidth(true);
        grid.addColumn(property -> property.getMonthlyRent().toPlainString())
                .setHeader("Monthly rent (UGX)").setAutoWidth(true);
        grid.setAllRowsVisible(true);
        status.getElement().setAttribute("role", "status");

        add(new H1("Properties"), new HorizontalLayout(addProperty, reload), status, grid);
        load(repository);
    }

    private void load(PropertyRepository repository) {
        try {
            var properties = repository.findAll();
            grid.setItems(properties);
            grid.setVisible(!properties.isEmpty());
            status.setText(properties.isEmpty() ? "No properties yet." : "");
        } catch (PropertyStorageException e) {
            LOG.error("Unable to list properties", e);
            grid.setVisible(false);
            status.setText("Properties could not be loaded. Check that the data file is readable, then refresh.");
        }
    }
}
