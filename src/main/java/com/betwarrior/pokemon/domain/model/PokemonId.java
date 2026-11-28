package com.betwarrior.pokemon.domain.model;

import java.util.Objects;
import java.util.UUID;

public final class PokemonId {
    private final UUID value;

    public PokemonId(UUID value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public UUID value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PokemonId && value.equals(((PokemonId) o).value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
