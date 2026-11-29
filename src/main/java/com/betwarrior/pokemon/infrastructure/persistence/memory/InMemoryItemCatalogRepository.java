package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.service.ItemCatalogRepository;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryItemCatalogRepository implements ItemCatalogRepository {
    private final ConcurrentMap<Integer, ItemCatalogEntry> values = new ConcurrentHashMap<>();

    public Mono<ItemCatalogEntry> findById(int id) {
        return Mono.defer(() -> Mono.justOrEmpty(values.get(id)));
    }

    public Mono<ItemCatalogEntry> save(ItemCatalogEntry value) {
        return Mono.fromSupplier(() -> values.compute(value.id().value(), (id, old) -> value));
    }
}
