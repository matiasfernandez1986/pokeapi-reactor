package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import reactor.core.publisher.Mono;

/**
 * Local catalog for the external species data used by the application.
 */
public interface PokemonSpeciesRepository {
    Mono<PokemonSpeciesSummary> findById(int externalId);

    Mono<PokemonSpeciesSummary> save(PokemonSpeciesSummary species);
}
