package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PostgresCaptureCatalogRepositoryTest {
    @Test
    void givenItemWhenSavedThenUsesIdempotentUpsert() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(anyString(), any())).thenReturn(statement);
        when(statement.then()).thenReturn(Mono.empty());
        ItemCatalogEntry item = new ItemCatalogEntry(new ExternalResourceId(4), "poke-ball", "standard-balls");
        StepVerifier.create(new PostgresItemCatalogRepository(client).save(item)).expectNext(item).verifyComplete();
        org.mockito.Mockito.verify(client).sql(org.mockito.ArgumentMatchers.contains("ON CONFLICT (id) DO UPDATE"));
    }

    @Test
    void givenLocationWhenSavedThenUsesIdempotentUpsert() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(anyString(), any())).thenReturn(statement);
        when(statement.then()).thenReturn(Mono.empty());
        LocationAreaCatalogEntry area = new LocationAreaCatalogEntry(new ExternalResourceId(1), "forest");
        StepVerifier.create(new PostgresLocationAreaCatalogRepository(client).save(area)).expectNext(area).verifyComplete();
        org.mockito.Mockito.verify(client).sql(org.mockito.ArgumentMatchers.contains("ON CONFLICT (id) DO UPDATE"));
    }
}
