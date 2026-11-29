package com.betwarrior.pokemon.domain.model;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

import java.util.Objects;

/**
 * A trainer registered in this application's own catalogue.
 */
public final class Trainer {
    private final TrainerId id;
    private final String name;

    public Trainer(TrainerId id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        if (name == null || name.trim().isEmpty()) throw new DomainException("Trainer name is required");
        this.name = name.trim();
    }

    public TrainerId id() {
        return id;
    }

    public String name() {
        return name;
    }
}
