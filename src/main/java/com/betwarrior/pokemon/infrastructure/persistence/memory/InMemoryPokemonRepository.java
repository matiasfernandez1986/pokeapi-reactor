package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.StorageSession;
import com.betwarrior.pokemon.domain.service.StorageUnitOfWork;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Semaphore;
import java.util.function.Function;

public final class InMemoryPokemonRepository implements PokemonRepository, StorageUnitOfWork {
    private final ConcurrentMap<String, Pokemon> data = new ConcurrentHashMap<>();
    private final Semaphore writer = new Semaphore(1);

    public Mono<Long> countByLocation(StorageLocation location) {
        return findByLocation(location).count();
    }

    public Mono<Pokemon> save(Pokemon pokemon) {
        return execute(session -> session.insert(pokemon));
    }

    @Override
    public Mono<Pokemon> findById(PokemonId id) {
        return Mono.fromSupplier(() -> {
            synchronized (data) {
                return data.get(id.value().toString());
            }
        });
    }

    public Flux<Pokemon> findByLocation(StorageLocation location) {
        return Flux.defer(() -> {
                    synchronized (data) {
                        return Flux.fromIterable(new ArrayList<>(data.values()));
                    }
                }).filter(pokemon -> pokemon.location() == location)
                .sort(Comparator.comparingInt(Pokemon::slot));
    }

    @Override
    public <T> Mono<T> execute(Function<StorageSession, Mono<T>> operation) {
        return Mono.usingWhen(
                Mono.fromCallable(() -> {
                    writer.acquire();
                    return new MemorySession(new HashMap<>(data));
                }).subscribeOn(Schedulers.boundedElastic()),
                session -> Mono.defer(() -> operation.apply(session))
                        .doOnSuccess(value -> {
                            synchronized (data) {
                                data.clear();
                                data.putAll(session.staged);
                            }
                        }),
                session -> Mono.fromRunnable(writer::release),
                (session, error) -> Mono.fromRunnable(writer::release),
                session -> Mono.fromRunnable(writer::release));
    }

    private static final class MemorySession implements StorageSession {
        private final Map<String, Pokemon> staged;

        private MemorySession(Map<String, Pokemon> staged) {
            this.staged = staged;
        }

        public Mono<Pokemon> findById(PokemonId id) {
            return Mono.defer(() -> Mono.justOrEmpty(staged.get(id.value().toString())));
        }

        public Flux<Pokemon> findAll() {
            return Flux.defer(() -> Flux.fromIterable(new ArrayList<>(staged.values())));
        }

        public Mono<Pokemon> insert(Pokemon pokemon) {
            return Mono.fromSupplier(() -> {
                staged.put(pokemon.id().value().toString(), pokemon);
                return pokemon;
            });
        }

        public Mono<Pokemon> update(Pokemon pokemon) {
            return insert(pokemon);
        }
    }
}
