package com.betwarrior.pokemon.domain.model.summary;

import com.betwarrior.pokemon.domain.model.Pokemon;

import java.util.Objects;

/**
 * A query projection joining an owned Pokemon with current catalogue presentation data.
 */
public final class PokemonSummary {
    private final Pokemon pokemon;
    private final PokemonSpeciesSummary species;

    public PokemonSummary(Pokemon pokemon, PokemonSpeciesSummary species) {
        this.pokemon = Objects.requireNonNull(pokemon, "pokemon");
        this.species = Objects.requireNonNull(species, "species");
    }

    public Pokemon pokemon() {
        return pokemon;
    }

    public PokemonSpeciesSummary species() {
        return species;
    }
}
