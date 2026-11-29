package com.betwarrior.pokemon.domain.model;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

/**
 * Numeric identifier of a resource owned by an external catalogue such as PokéAPI.
 */
public final class ExternalResourceId {
    private final int value;

    public ExternalResourceId(int value) {
        if (value <= 0) throw new DomainException("External resource id must be positive");
        this.value = value;
    }

    public int value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ExternalResourceId && value == ((ExternalResourceId) other).value;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(value);
    }

    @Override
    public String toString() {
        return Integer.toString(value);
    }
}
