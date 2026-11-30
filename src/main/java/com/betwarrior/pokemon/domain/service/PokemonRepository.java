package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PokemonRepository {
    Mono<Long> countByLocation(StorageLocation location);

    Mono<Pokemon> save(Pokemon pokemon);

    Mono<Pokemon> findById(PokemonId id);

    Flux<Pokemon> findByLocation(StorageLocation location);

    default Mono<Pokemon> findById(PokemonId id, TrainerId owner) {
        return findById(id).filter(pokemon -> pokemon.ownerTrainerId().equals(owner));
    }

    default Flux<Pokemon> findByLocation(StorageLocation location, TrainerId owner) {
        return findByLocation(location).filter(pokemon -> pokemon.ownerTrainerId().equals(owner));
    }

}
