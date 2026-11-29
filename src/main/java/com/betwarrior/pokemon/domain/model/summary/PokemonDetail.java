package com.betwarrior.pokemon.domain.model.summary;

import com.betwarrior.pokemon.domain.model.Pokemon;

import java.util.Objects;
import java.util.Optional;

/**
 * Owned Pokemon data with optional catalogue presentation data.
 */
public final class PokemonDetail {
    private final Pokemon pokemon;
    private final PokemonSpeciesSummary species;

    public PokemonDetail(Pokemon pokemon, PokemonSpeciesSummary species) {
        this.pokemon = Objects.requireNonNull(pokemon, "pokemon");
        this.species = species;
    }

    public Pokemon pokemon() {
        return pokemon;
    }

    public Optional<PokemonSpeciesSummary> species() {
        return Optional.ofNullable(species);
    }
}
