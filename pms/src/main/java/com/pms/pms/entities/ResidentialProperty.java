package com.pms.pms.entities;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.UUID;

public final class ResidentialProperty extends Property {
    private final int bedrooms;

    @JsonCreator
    public ResidentialProperty(
            @JsonProperty("id") UUID id, @JsonProperty("version") long version,
            @JsonProperty("name") String name, @JsonProperty("address") String address,
            @JsonProperty("monthlyRent") BigDecimal monthlyRent,
            @JsonProperty(value = "bedrooms", required = true) int bedrooms) {
        super(id, version, name, address, monthlyRent);
        if (bedrooms < 0) {
            throw new IllegalArgumentException("Enter zero bedrooms for a studio, or a positive bedroom count.");
        }
        this.bedrooms = bedrooms;
    }

    public int getBedrooms() { return bedrooms; }

    @Override
    public String typeLabel() { return "Residential"; }

    @Override
    public String describeSpace() {
        if (bedrooms == 0) {
            return "Studio";
        }
        return bedrooms + (bedrooms == 1 ? " bedroom" : " bedrooms");
    }
}
