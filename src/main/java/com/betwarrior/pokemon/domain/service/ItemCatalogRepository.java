package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import reactor.core.publisher.Mono;

public interface ItemCatalogRepository {
    Mono<ItemCatalogEntry> findById(int externalId);

    Mono<ItemCatalogEntry> save(ItemCatalogEntry item);
}
