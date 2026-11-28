package com.betwarrior.pokemon.domain.model;

import java.util.Objects;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;

public final class PokemonSpecies {
    private final String name;
    private final BaseStats baseStats;

    public PokemonSpecies(String name, BaseStats baseStats) {
        if (name == null || name.trim().isEmpty()) {
            throw new DomainException("Species name is required");
        }
        this.name = name.trim();
        this.baseStats = Objects.requireNonNull(baseStats, "baseStats");
    }

    public String name() {
        return name;
    }

    public BaseStats baseStats() {
        return baseStats;
    }
}
