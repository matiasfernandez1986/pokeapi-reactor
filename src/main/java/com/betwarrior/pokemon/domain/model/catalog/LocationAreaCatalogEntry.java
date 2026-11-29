package com.betwarrior.pokemon.domain.model.catalog;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;

import java.util.Objects;

/**
 * Minimal external location-area data required by capture metadata.
 */
public final class LocationAreaCatalogEntry {
    private final ExternalResourceId id;
    private final String name;

    public LocationAreaCatalogEntry(ExternalResourceId id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
    }

    public ExternalResourceId id() {
        return id;
    }

    public String name() {
        return name;
    }
}
