package com.pms.pms.data;

import com.pms.pms.entities.Property;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyRepository {
    List<Property> findAll();
    Optional<Property> findById(UUID id);
    void create(Property property);
    void update(long expectedVersion, Property property);
    void delete(UUID id, long expectedVersion);
}
