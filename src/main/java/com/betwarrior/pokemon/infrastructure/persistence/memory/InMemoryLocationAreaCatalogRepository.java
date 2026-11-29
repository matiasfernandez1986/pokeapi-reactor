package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import com.betwarrior.pokemon.domain.service.LocationAreaCatalogRepository;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryLocationAreaCatalogRepository implements LocationAreaCatalogRepository {
    private final ConcurrentMap<Integer, LocationAreaCatalogEntry> values = new ConcurrentHashMap<>();

    public Mono<LocationAreaCatalogEntry> findById(int id) {
        return Mono.defer(() -> Mono.justOrEmpty(values.get(id)));
    }

    public Mono<LocationAreaCatalogEntry> save(LocationAreaCatalogEntry value) {
        return Mono.fromSupplier(() -> values.compute(value.id().value(), (id, old) -> value));
    }
}
