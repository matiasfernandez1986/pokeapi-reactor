package com.betwarrior.pokemon.domain.model;

import java.util.Objects;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;

public final class PokemonSpecies {
    private final ExternalResourceId id;
    private final BaseStats baseStats;

    public PokemonSpecies(ExternalResourceId id, BaseStats baseStats) {
        this.id = Objects.requireNonNull(id, "id");
        this.baseStats = Objects.requireNonNull(baseStats, "baseStats");
    }

    public ExternalResourceId id() {
        return id;
    }

    public BaseStats baseStats() {
        return baseStats;
    }
}
