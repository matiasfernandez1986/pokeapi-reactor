package com.betwarrior.pokemon.domain.model.storage;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public final class EquippedItem {
    private final String name;

    public EquippedItem(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new DomainException("Equipped item is required");
        }
        this.name = name.trim();
    }

    public String name() {
        return name;
    }
}
