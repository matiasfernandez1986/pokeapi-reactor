package com.betwarrior.pokemon.domain.model.storage;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public final class EquippedItem {
    private final com.betwarrior.pokemon.domain.model.ExternalResourceId id;

    public EquippedItem(com.betwarrior.pokemon.domain.model.ExternalResourceId id) {
        this.id = java.util.Objects.requireNonNull(id, "id");
    }

    public com.betwarrior.pokemon.domain.model.ExternalResourceId id() {
        return id;
    }
}
