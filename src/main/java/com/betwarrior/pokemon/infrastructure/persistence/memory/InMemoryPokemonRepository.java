package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryPokemonRepository implements PokemonRepository {
    private final ConcurrentMap<String, Pokemon> data = new ConcurrentHashMap<>();

    public Mono<Long> countByLocation(StorageLocation location) {
        return Mono.fromSupplier(() -> data.values().stream()
                .filter(pokemon -> pokemon.location() == location)
                .count());
    }

    public Mono<Pokemon> save(Pokemon pokemon) {
        return Mono.fromSupplier(() -> {
            data.put(pokemon.id().value().toString(), pokemon);
            return pokemon;
        });
    }

    @Override
    public Mono<Pokemon> findById(PokemonId id) {
        return Mono.fromSupplier(() -> data.get(id.value().toString()));
    }

    public Flux<Pokemon> findByLocation(StorageLocation location) {
        return Flux.defer(() -> Flux.fromIterable(data.values())
                .filter(pokemon -> pokemon.location() == location));
    }
}
