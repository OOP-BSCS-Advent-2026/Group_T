package com.pms.pms.entities;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.UUID;

public final class CommercialProperty extends Property {
    private final BigDecimal floorArea;

    @JsonCreator
    public CommercialProperty(
            @JsonProperty("id") UUID id, @JsonProperty("version") long version,
            @JsonProperty("name") String name, @JsonProperty("address") String address,
            @JsonProperty("monthlyRent") BigDecimal monthlyRent,
            @JsonProperty("floorArea") BigDecimal floorArea) {
        super(id, version, name, address, monthlyRent);
        if (floorArea == null || floorArea.signum() <= 0) {
            throw new IllegalArgumentException("Enter a floor area greater than zero.");
        }
        this.floorArea = floorArea;
    }

    public BigDecimal getFloorArea() { return floorArea; }

    @Override
    public String typeLabel() { return "Commercial"; }

    @Override
    public String describeSpace() { return floorArea.stripTrailingZeros().toPlainString() + " m²"; }
}
