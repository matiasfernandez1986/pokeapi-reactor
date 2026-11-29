package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCaptureCatalogRepositoryTest {
    @Test
    void givenUnknownIdsWhenReadThenReturnsEmpty() {
        StepVerifier.create(new InMemoryItemCatalogRepository().findById(4)).verifyComplete();
        StepVerifier.create(new InMemoryLocationAreaCatalogRepository().findById(1)).verifyComplete();
    }

    @Test
    void givenCatalogEntriesWhenSavedThenCanBeReadAndUpserted() {
        InMemoryItemCatalogRepository items = new InMemoryItemCatalogRepository();
        ItemCatalogEntry first = new ItemCatalogEntry(new ExternalResourceId(4), "poke-ball", "standard-balls");
        ItemCatalogEntry updated = new ItemCatalogEntry(new ExternalResourceId(4), "great-ball", "standard-balls");
        StepVerifier.create(items.save(first).then(items.save(updated)).then(items.findById(4)))
                .assertNext(value -> assertThat(value.name()).isEqualTo("great-ball")).verifyComplete();

        InMemoryLocationAreaCatalogRepository locations = new InMemoryLocationAreaCatalogRepository();
        LocationAreaCatalogEntry area = new LocationAreaCatalogEntry(new ExternalResourceId(1), "forest");
        StepVerifier.create(locations.save(area).then(locations.findById(1)))
                .assertNext(value -> assertThat(value.name()).isEqualTo("forest")).verifyComplete();
    }
}
