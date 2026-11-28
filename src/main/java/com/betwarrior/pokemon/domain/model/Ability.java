package com.betwarrior.pokemon.domain.model;

public final class Ability {
    private final ExternalResourceId id;

    public Ability(ExternalResourceId id) {
        this.id = java.util.Objects.requireNonNull(id, "id");
    }

    public ExternalResourceId id() {
        return id;
    }
}
