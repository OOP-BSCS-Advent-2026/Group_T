package com.pms.pms.views;

import com.pms.pms.utils.PropertyConflictException;
import com.pms.pms.utils.PropertyNotFoundException;
import com.pms.pms.data.PropertyRepository;
import com.pms.pms.utils.PropertyStorageException;
import com.pms.pms.entities.CommercialProperty;
import com.pms.pms.entities.Property;
import com.pms.pms.entities.ResidentialProperty;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

@Route("property")
@PageTitle("Property")
public class PropertyView extends VerticalLayout implements HasUrlParameter<String> {
    private static final Logger LOG = LoggerFactory.getLogger(PropertyView.class);
    private enum PropertyType { RESIDENTIAL, COMMERCIAL }

    private final PropertyRepository repository;
    private final H1 heading = new H1("Property");
    private final Span status = new Span();
    private final Select<PropertyType> type = new Select<>();
    private final TextField name = new TextField("Name");
    private final TextField address = new TextField("Address");
    private final BigDecimalField rent = new BigDecimalField("Monthly rent (UGX)");
    private final IntegerField bedrooms = new IntegerField("Bedrooms");
    private final BigDecimalField floorArea = new BigDecimalField("Floor area (m²)");
    private final FormLayout form = new FormLayout();
    private final Button save = new Button("Save", event -> saveProperty());
    private final Button delete = new Button("Delete", event -> confirmDelete());
    private final Button reload = new Button("Reload record");
    private Property original;

    public PropertyView(PropertyRepository repository) {
        this.repository = repository;
        type.setLabel("Type");
        type.setItems(PropertyType.values());
        type.setItemLabelGenerator(value -> value == PropertyType.RESIDENTIAL ? "Residential" : "Commercial");
        type.addValueChangeListener(event -> {
            bedrooms.setVisible(event.getValue() == PropertyType.RESIDENTIAL);
            floorArea.setVisible(event.getValue() == PropertyType.COMMERCIAL);
        });
        name.setMaxLength(100);
        address.setMaxLength(200);
        bedrooms.setMin(0);
        bedrooms.setHelperText("Enter 0 for a studio.");
        status.getElement().setAttribute("role", "alert");
        form.add(type, name, address, rent, bedrooms, floorArea);
        form.setMaxWidth("48rem");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        reload.addClickListener(event -> {
            if (original != null) {
                load(original.getId());
            }
        });
        add(new RouterLink("Back to properties", HomeView.class), heading, status,
                form, new HorizontalLayout(save, delete, reload));
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        original = null;
        status.setText("");
        if ("new".equals(parameter)) {
            heading.setText("Add property");
            type.setValue(PropertyType.RESIDENTIAL);
            name.clear();
            address.clear();
            rent.clear();
            bedrooms.clear();
            floorArea.clear();
            showEditor(true);
            return;
        }
        try {
            load(UUID.fromString(parameter));
        } catch (IllegalArgumentException e) {
            showEditor(false);
            status.setText("The property link is invalid.");
        }
    }

    private void load(UUID id) {
        heading.setText("Edit property");
        status.setText("");
        try {
            original = repository.findById(id).orElseThrow(PropertyNotFoundException::new);
            name.setValue(original.getName());
            address.setValue(original.getAddress());
            rent.setValue(original.getMonthlyRent());
            if (original instanceof ResidentialProperty residential) {
                type.setValue(PropertyType.RESIDENTIAL);
                bedrooms.setValue(residential.getBedrooms());
                floorArea.clear();
            } else if (original instanceof CommercialProperty commercial) {
                type.setValue(PropertyType.COMMERCIAL);
                floorArea.setValue(commercial.getFloorArea());
                bedrooms.clear();
            }
            showEditor(true);
        } catch (PropertyNotFoundException e) {
            showEditor(false);
            status.setText(e.getMessage());
        } catch (PropertyStorageException e) {
            showEditor(false);
            reportStorageFailure("load", e);
        }
    }

    private void showEditor(boolean visible) {
        form.setVisible(visible);
        save.setVisible(visible);
        delete.setVisible(visible && original != null);
        reload.setVisible(visible && original != null);
    }

    private void saveProperty() {
        try {
            PropertyType selectedType = type.getValue();
            if (selectedType == null) {
                throw new IllegalArgumentException("Select a property type.");
            }
            UUID id = original == null ? UUID.randomUUID() : original.getId();
            long version = original == null ? 1 : Math.incrementExact(original.getVersion());
            Property replacement = switch (selectedType) {
                case RESIDENTIAL -> {
                    if (bedrooms.getValue() == null) {
                        throw new IllegalArgumentException("Enter the number of bedrooms.");
                    }
                    yield new ResidentialProperty(id, version, name.getValue(), address.getValue(),
                            rent.getValue(), bedrooms.getValue());
                }
                case COMMERCIAL -> new CommercialProperty(id, version, name.getValue(), address.getValue(),
                        rent.getValue(), floorArea.getValue());
            };
            if (original == null) {
                repository.create(replacement);
            } else {
                repository.update(original.getVersion(), replacement);
            }
            returnToList();
        } catch (IllegalArgumentException | PropertyNotFoundException | PropertyConflictException e) {
            status.setText(e.getMessage());
        } catch (PropertyStorageException e) {
            reportStorageFailure("save", e);
        }
    }

    private void confirmDelete() {
        Property selected = original;
        ConfirmDialog confirmation = new ConfirmDialog();
        confirmation.setHeader("Delete property?");
        confirmation.setText("Permanently delete “" + selected.getName() + "”?");
        confirmation.setCancelable(true);
        confirmation.setConfirmText("Delete");
        confirmation.setConfirmButtonTheme("error primary");
        confirmation.addConfirmListener(event -> {
            try {
                repository.delete(selected.getId(), selected.getVersion());
                returnToList();
            } catch (PropertyNotFoundException | PropertyConflictException e) {
                status.setText(e.getMessage());
            } catch (PropertyStorageException e) {
                reportStorageFailure("delete", e);
            }
        });
        confirmation.open();
    }

    private void reportStorageFailure(String operation, PropertyStorageException error) {
        LOG.error("Unable to {} property", operation, error);
        status.setText("Could not " + operation + " the property. Check the data file and try again.");
    }

    private void returnToList() {
        getUI().ifPresent(ui -> ui.navigate(HomeView.class));
    }
}
