package com.betwarrior.pokemon.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Identity of a trainer in this application, independent of PokéAPI.
 */
public final class TrainerId {
    private final UUID value;

    public TrainerId(UUID value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public UUID value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TrainerId && value.equals(((TrainerId) other).value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
