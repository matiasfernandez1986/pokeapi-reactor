package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import reactor.core.publisher.Mono;

public interface LocationAreaCatalogRepository {
    Mono<LocationAreaCatalogEntry> findById(int externalId);

    Mono<LocationAreaCatalogEntry> save(LocationAreaCatalogEntry location);
}
