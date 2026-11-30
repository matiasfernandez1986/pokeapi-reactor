package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Persistence operations available within a protected storage transaction.
 */
public interface StorageSession {
    Mono<Pokemon> findById(PokemonId id);

    Flux<Pokemon> findAll();

    Mono<Pokemon> insert(Pokemon pokemon);

    Mono<Pokemon> update(Pokemon pokemon);

    default Mono<Pokemon> findById(PokemonId id, TrainerId owner) {
        return findById(id).filter(pokemon -> pokemon.ownerTrainerId().equals(owner));
    }

    default Flux<Pokemon> findAll(TrainerId owner) {
        return findAll().filter(pokemon -> pokemon.ownerTrainerId().equals(owner));
    }
}
