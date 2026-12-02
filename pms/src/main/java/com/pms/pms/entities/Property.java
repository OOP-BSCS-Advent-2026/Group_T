package com.pms.pms.entities;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.math.BigDecimal;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = ResidentialProperty.class, name = "residential"),
    @JsonSubTypes.Type(value = CommercialProperty.class, name = "commercial")
})
public abstract sealed class Property permits ResidentialProperty, CommercialProperty {
    private final UUID id;
    private final long version;
    private final String name;
    private final String address;
    private final BigDecimal monthlyRent;

    protected Property(UUID id, long version, String name, String address, BigDecimal monthlyRent) {
        if (id == null || version < 1) {
            throw new IllegalArgumentException("The property identity is invalid.");
        }
        if (monthlyRent == null || monthlyRent.signum() < 0) {
            throw new IllegalArgumentException("Enter a monthly rent of zero or more.");
        }
        this.id = id;
        this.version = version;
        this.name = requiredText(name, "Name", 100);
        this.address = requiredText(address, "Address", 200);
        this.monthlyRent = monthlyRent;
    }

    private static String requiredText(String value, String label, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength) {
            throw new IllegalArgumentException(label + " must contain 1 to " + maxLength + " characters.");
        }
        return value.strip();
    }

    public UUID getId() { return id; }
    public long getVersion() { return version; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public BigDecimal getMonthlyRent() { return monthlyRent; }

    public abstract String typeLabel();
    public abstract String describeSpace();
}
