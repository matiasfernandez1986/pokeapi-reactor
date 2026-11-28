package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import reactor.core.publisher.Mono;

public interface PokemonRepository {
    Mono<Long> countByLocation(StorageLocation location);

    Mono<Pokemon> save(Pokemon pokemon);
}
