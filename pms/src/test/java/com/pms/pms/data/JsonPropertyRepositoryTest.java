package com.pms.pms.data;

import com.pms.pms.entities.CommercialProperty;
import com.pms.pms.entities.ResidentialProperty;
import com.pms.pms.utils.PropertyConflictException;
import com.pms.pms.utils.PropertyNotFoundException;
import com.pms.pms.utils.PropertyStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JsonPropertyRepositoryTest {
    @TempDir
    Path directory;

    @Test
    void createsReadsUpdatesAndDeletesAcrossRepositoryInstances() {
        Path file = directory.resolve("data/properties.json");
        var repository = new JsonPropertyRepository(file);
        UUID apartmentId = UUID.randomUUID();
        UUID shopId = UUID.randomUUID();

        assertTrue(repository.findAll().isEmpty());
        repository.create(new ResidentialProperty(apartmentId, 1, "Apartment", "Mukono",
                new BigDecimal("450000"), 2));
        repository.create(new CommercialProperty(shopId, 1, "Shop", "Kampala",
                new BigDecimal("900000"), new BigDecimal("24.5")));

        var reopened = new JsonPropertyRepository(file);
        assertEquals("2 bedrooms", reopened.findById(apartmentId).orElseThrow().describeSpace());
        assertEquals("24.5 m²", reopened.findById(shopId).orElseThrow().describeSpace());
        reopened.update(1, new ResidentialProperty(apartmentId, 2, "Studio", "Mukono",
                new BigDecimal("300000"), 0));
        reopened.delete(shopId, 1);

        var records = repository.findAll();
        assertEquals(1, records.size());
        assertEquals("Studio", records.getFirst().describeSpace());
        assertEquals(2, records.getFirst().getVersion());
        assertEquals(new BigDecimal("300000"), records.getFirst().getMonthlyRent());
        assertTrue(repository.findById(shopId).isEmpty());
    }

    @Test
    void rejectsDuplicateIdsStaleWritesAndMissingRecords() {
        var repository = new JsonPropertyRepository(directory.resolve("properties.json"));
        UUID id = UUID.randomUUID();
        var initial = new ResidentialProperty(id, 1, "Apartment", "Mukono", BigDecimal.ZERO, 1);
        var updated = new ResidentialProperty(id, 2, "Updated", "Mukono", BigDecimal.ZERO, 1);

        repository.create(initial);
        assertThrows(PropertyConflictException.class, () -> repository.create(initial));
        repository.update(1, updated);
        assertThrows(PropertyConflictException.class, () -> repository.update(1, updated));
        assertThrows(PropertyConflictException.class, () -> repository.delete(id, 1));
        assertThrows(PropertyNotFoundException.class, () -> repository.delete(UUID.randomUUID(), 1));
        assertEquals("Updated", repository.findById(id).orElseThrow().getName());
    }

    @Test
    void refusesToOverwriteCorruptData() throws Exception {
        Path file = directory.resolve("properties.json");
        String malformed = "[this is incomplete";
        Files.writeString(file, malformed);
        var repository = new JsonPropertyRepository(file);
        var property = new ResidentialProperty(UUID.randomUUID(), 1, "Home", "Mukono", BigDecimal.ZERO, 1);

        assertThrows(PropertyStorageException.class, repository::findAll);
        assertThrows(PropertyStorageException.class, () -> repository.create(property));
        assertEquals(malformed, Files.readString(file));
    }

    @Test
    void rejectsInvalidDomainValues() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> new ResidentialProperty(id, 1, " ", "Mukono", BigDecimal.ZERO, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ResidentialProperty(id, 1, "Home", "Mukono", new BigDecimal("-1"), 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ResidentialProperty(id, 1, "Home", "Mukono", BigDecimal.ZERO, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new CommercialProperty(id, 1, "Shop", "Mukono", BigDecimal.ZERO, BigDecimal.ZERO));
    }
}
