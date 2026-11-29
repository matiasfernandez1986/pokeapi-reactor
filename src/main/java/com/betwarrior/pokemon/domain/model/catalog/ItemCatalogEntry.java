package com.betwarrior.pokemon.domain.model.catalog;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;

import java.util.Objects;

/**
 * Minimal external item data required by capture validation.
 */
public final class ItemCatalogEntry {
    private final ExternalResourceId id;
    private final String name;
    private final String category;

    public ItemCatalogEntry(ExternalResourceId id, String name, String category) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.category = category;
    }

    public ExternalResourceId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String category() {
        return category;
    }

    public boolean isPokeBall() {
        return category != null && category.contains("ball");
    }
}
