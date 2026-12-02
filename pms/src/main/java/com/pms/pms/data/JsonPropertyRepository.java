package com.pms.pms.data;

import com.pms.pms.entities.Property;
import com.pms.pms.utils.PropertyConflictException;
import com.pms.pms.utils.PropertyNotFoundException;
import com.pms.pms.utils.PropertyStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JsonPropertyRepository implements PropertyRepository {
    private static final TypeReference<List<Property>> PROPERTY_LIST = new TypeReference<>() {};
    private final Path file;
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .build();

    public JsonPropertyRepository(@Value("${pms.data-file:data/properties.json}") Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    @Override
    public synchronized List<Property> findAll() {
        return List.copyOf(read().values());
    }

    @Override
    public synchronized Optional<Property> findById(UUID id) {
        return Optional.ofNullable(read().get(id));
    }

    @Override
    public synchronized void create(Property property) {
        Map<UUID, Property> properties = read();
        if (property.getVersion() != 1) {
            throw new IllegalArgumentException("A new property must start at version one.");
        }
        if (properties.putIfAbsent(property.getId(), property) != null) {
            throw new PropertyConflictException();
        }
        write(properties);
    }

    @Override
    public synchronized void update(long expectedVersion, Property property) {
        Map<UUID, Property> properties = read();
        requireVersion(properties.get(property.getId()), expectedVersion);
        if (property.getVersion() != Math.incrementExact(expectedVersion)) {
            throw new IllegalArgumentException("The replacement property has an invalid version.");
        }
        properties.put(property.getId(), property);
        write(properties);
    }

    @Override
    public synchronized void delete(UUID id, long expectedVersion) {
        Map<UUID, Property> properties = read();
        requireVersion(properties.get(id), expectedVersion);
        properties.remove(id);
        write(properties);
    }

    private static void requireVersion(Property property, long expectedVersion) {
        if (property == null) {
            throw new PropertyNotFoundException();
        }
        if (property.getVersion() != expectedVersion) {
            throw new PropertyConflictException();
        }
    }

    private Map<UUID, Property> read() {
        var properties = new LinkedHashMap<UUID, Property>();
        try {
            byte[] contents = Files.readAllBytes(file);
            List<Property> stored = mapper.readValue(contents, PROPERTY_LIST);
            if (stored == null) {
                throw new IOException("Expected an array of properties.");
            }
            for (Property property : stored) {
                if (property == null || properties.putIfAbsent(property.getId(), property) != null) {
                    throw new IOException("The property file contains a null record or duplicate ID.");
                }
            }
            return properties;
        } catch (NoSuchFileException e) {
            return properties;
        } catch (IOException | tools.jackson.core.JacksonException e) {
            throw new PropertyStorageException("Could not read the property file.", e);
        }
    }

    private void write(Map<UUID, Property> properties) {
        try {
            byte[] contents = mapper.writerFor(PROPERTY_LIST).withDefaultPrettyPrinter()
                    .writeValueAsBytes(List.copyOf(properties.values()));
            Files.createDirectories(file.getParent());
            Path temporary = Files.createTempFile(file.getParent(), ".properties-", ".tmp");
            try {
                Files.write(temporary, contents);
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException | RuntimeException failure) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        } catch (IOException | tools.jackson.core.JacksonException e) {
            throw new PropertyStorageException("Could not save the property file.", e);
        }
    }
}
