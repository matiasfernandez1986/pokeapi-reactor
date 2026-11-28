package com.betwarrior.pokemon.domain.model;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public final class Ability {
    private final String name;

    public Ability(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new DomainException("Ability name is required");
        }
        this.name = name.trim();
    }

    public String name() {
        return name;
    }
}
