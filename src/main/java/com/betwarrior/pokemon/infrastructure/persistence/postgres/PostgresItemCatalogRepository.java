package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.service.ItemCatalogRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public final class PostgresItemCatalogRepository implements ItemCatalogRepository {
    private final DatabaseClient client;

    public PostgresItemCatalogRepository(DatabaseClient client) {
        this.client = client;
    }

    public Mono<ItemCatalogEntry> findById(int id) {
        return client.sql("SELECT id, name, category FROM capture_item WHERE id = :id").bind("id", id)
                .map((row, meta) -> new ItemCatalogEntry(new ExternalResourceId(row.get("id", Integer.class)),
                        row.get("name", String.class), row.get("category", String.class))).one();
    }

    public Mono<ItemCatalogEntry> save(ItemCatalogEntry value) {
        DatabaseClient.GenericExecuteSpec statement = client.sql("INSERT INTO capture_item (id,name,category) VALUES (:id,:name,:category) ON CONFLICT (id) DO UPDATE SET name=EXCLUDED.name, category=EXCLUDED.category")
                .bind("id", value.id().value()).bind("name", value.name());
        statement = value.category() == null ? statement.bindNull("category", String.class) : statement.bind("category", value.category());
        return statement.then().thenReturn(value);
    }
}
