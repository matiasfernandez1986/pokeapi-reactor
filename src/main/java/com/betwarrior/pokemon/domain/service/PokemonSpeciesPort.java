package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import reactor.core.publisher.Mono;

public interface PokemonSpeciesPort {
    Mono<PokemonSpecies> findById(int id);

    /** Validate that referenced catalogue IDs exist and belong to the requested Pokémon where applicable. */
    default Mono<Void> validateResources(int speciesId, int abilityId, java.util.List<Integer> moveIds,
            Integer itemId, int pokeballId, int locationId) {
        return Mono.empty();
    }
}
