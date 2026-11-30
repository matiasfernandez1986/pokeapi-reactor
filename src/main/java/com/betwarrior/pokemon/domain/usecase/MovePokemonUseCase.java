package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonStorageService;
import com.betwarrior.pokemon.domain.service.StorageUnitOfWork;
import reactor.core.publisher.Mono;

import java.util.Objects;

public final class MovePokemonUseCase {
    private final StorageUnitOfWork storageUnitOfWork;
    private final PokemonStorageService storage = new PokemonStorageService();

    public MovePokemonUseCase(StorageUnitOfWork storageUnitOfWork) {
        this.storageUnitOfWork = storageUnitOfWork;
    }

    public Mono<Pokemon> move(PokemonId id, StorageLocation destination) {
        return move(id, destination, null);
    }

    public Mono<Pokemon> move(PokemonId id, StorageLocation destination, TrainerId owner) {
        return Mono.defer(() -> {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(destination, "destination");
            return storageUnitOfWork.execute(session -> (owner == null ? session.findById(id) : session.findById(id, owner))
                    .switchIfEmpty(Mono.error(new PokemonNotFoundException(id.value().toString())))
                    .flatMap(pokemon -> (owner == null ? session.findAll() : session.findAll(owner)).collectList()
                            .map(occupants -> storage.move(pokemon, destination, occupants))
                            .flatMap(session::update)));
        });
    }
}
