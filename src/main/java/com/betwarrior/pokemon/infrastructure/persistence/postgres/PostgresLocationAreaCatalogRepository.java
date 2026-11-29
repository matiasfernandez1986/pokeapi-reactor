package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import com.betwarrior.pokemon.domain.service.LocationAreaCatalogRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public final class PostgresLocationAreaCatalogRepository implements LocationAreaCatalogRepository {
    private final DatabaseClient client;

    public PostgresLocationAreaCatalogRepository(DatabaseClient client) {
        this.client = client;
    }

    public Mono<LocationAreaCatalogEntry> findById(int id) {
        return client.sql("SELECT id, name FROM capture_location_area WHERE id = :id").bind("id", id)
                .map((row, meta) -> new LocationAreaCatalogEntry(new ExternalResourceId(row.get("id", Integer.class)), row.get("name", String.class))).one();
    }

    public Mono<LocationAreaCatalogEntry> save(LocationAreaCatalogEntry value) {
        return client.sql("INSERT INTO capture_location_area (id,name) VALUES (:id,:name) ON CONFLICT (id) DO UPDATE SET name=EXCLUDED.name")
                .bind("id", value.id().value()).bind("name", value.name()).then().thenReturn(value);
    }
}
