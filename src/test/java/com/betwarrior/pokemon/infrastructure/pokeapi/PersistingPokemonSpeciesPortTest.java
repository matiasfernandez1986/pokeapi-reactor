package com.betwarrior.pokemon.infrastructure.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.exception.SpeciesEnrichmentUnavailableException;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
import com.betwarrior.pokemon.domain.service.ItemCatalogRepository;
import com.betwarrior.pokemon.domain.service.LocationAreaCatalogRepository;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import java.util.Arrays;
import java.util.EnumMap;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import org.junit.jupiter.api.Test;

class PersistingPokemonSpeciesPortTest {
    private final PokemonSpeciesPort external = mock(PokemonSpeciesPort.class);
    private final PokemonSpeciesRepository local = mock(PokemonSpeciesRepository.class);
    private final PersistingPokemonSpeciesPort port = new PersistingPokemonSpeciesPort(external, local);

    @Test
    void givenSpeciesInLocalCatalogWhenLookedUpThenDoesNotCallExternalProvider() {
        PokemonSpeciesSummary cached = species("local-pikachu");
        when(local.findById(25)).thenReturn(Mono.just(cached));

        StepVerifier.create(port.findSummaryById(25))
                .expectNext(cached).verifyComplete();

        verify(external, never()).findSummaryById(25);
    }

    @Test
    void givenCatalogMissWhenExternalSpeciesFoundThenPersistsAndReturnsIt() {
        PokemonSpeciesSummary fetched = species("pikachu");
        when(local.findById(25)).thenReturn(Mono.empty());
        when(external.findSummaryById(25)).thenReturn(Mono.just(fetched));
        when(local.save(fetched)).thenReturn(Mono.just(fetched));

        StepVerifier.create(port.findSummaryById(25))
                .expectNext(fetched).verifyComplete();

        verify(external).findSummaryById(25);
        verify(local).save(fetched);
    }

    @Test
    void givenLegacyCatalogEntryWithoutCaptureRelationsWhenLookedUpThenHydratesAndPersistsIt() {
        PokemonSpeciesSummary legacy = new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu",
                java.util.Collections.singletonList("electric"), new BaseStats(stats()), null);
        PokemonSpeciesSummary hydrated = species("pikachu");
        when(local.findById(25)).thenReturn(Mono.just(legacy));
        when(external.findSummaryById(25)).thenReturn(Mono.just(hydrated));
        when(local.save(hydrated)).thenReturn(Mono.just(hydrated));

        StepVerifier.create(port.findSummaryById(25)).expectNext(hydrated).verifyComplete();

        verify(external).findSummaryById(25);
        verify(local).save(hydrated);
    }

    @Test
    void givenCatalogMissWhenExternalLookupFailsThenPropagatesErrorWithoutSaving() {
        RuntimeException failure = new RuntimeException("PokéAPI unavailable");
        when(local.findById(25)).thenReturn(Mono.empty());
        when(external.findSummaryById(25)).thenReturn(Mono.error(failure));

        StepVerifier.create(port.findSummaryById(25)).expectErrorMatches(error ->
                error instanceof SpeciesEnrichmentUnavailableException && error.getCause() == failure).verify();
        verify(local, never()).save(org.mockito.ArgumentMatchers.any(PokemonSpeciesSummary.class));
    }

    @Test
    void givenSpeciesInLocalCatalogWhenDomainSpeciesRequestedThenMapsLocalSummary() {
        PokemonSpeciesSummary cached = species("pikachu");
        when(local.findById(25)).thenReturn(Mono.just(cached));

        StepVerifier.create(port.findById(25))
                .assertNext(value -> {
                    assertThat(value.id().value()).isEqualTo(25);
                    assertThat(value.baseStats()).isEqualTo(cached.baseStats());
                }).verifyComplete();
    }

    @Test
    void givenResourcesMissingLocallyWhenValidatedThenLoadsAndPersistsTranslatedResources() {
        ItemCatalogRepository itemCatalog = mock(ItemCatalogRepository.class);
        LocationAreaCatalogRepository locationCatalog = mock(LocationAreaCatalogRepository.class);
        PersistingPokemonSpeciesPort validatingPort = new PersistingPokemonSpeciesPort(external, local, itemCatalog, locationCatalog);
        PokemonSpeciesSummary completeSpecies = new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu",
                java.util.Collections.singletonList("electric"), new BaseStats(stats()), null,
                java.util.Collections.singletonList(9), java.util.Collections.singletonList(84));
        when(local.findById(25)).thenReturn(Mono.just(completeSpecies));
        when(itemCatalog.findById(4)).thenReturn(Mono.empty());
        when(itemCatalog.findById(132)).thenReturn(Mono.empty());
        when(locationCatalog.findById(1)).thenReturn(Mono.empty());
        ItemCatalogEntry ball = new ItemCatalogEntry(new ExternalResourceId(4), "poke-ball", "standard-balls");
        ItemCatalogEntry held = new ItemCatalogEntry(new ExternalResourceId(132), "oran-berry", "berries");
        LocationAreaCatalogEntry location = new LocationAreaCatalogEntry(new ExternalResourceId(1), "test-area");
        when(external.findItemById(4)).thenReturn(Mono.just(ball));
        when(external.findItemById(132)).thenReturn(Mono.just(held));
        when(external.findLocationAreaById(1)).thenReturn(Mono.just(location));
        when(itemCatalog.save(ball)).thenReturn(Mono.just(ball));
        when(itemCatalog.save(held)).thenReturn(Mono.just(held));
        when(locationCatalog.save(location)).thenReturn(Mono.just(location));

        StepVerifier.create(validatingPort.validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1))
                .verifyComplete();

        verify(itemCatalog).save(ball);
        verify(itemCatalog).save(held);
        verify(locationCatalog).save(location);
        verify(external, never()).validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1);
    }

    @Test
    void givenResourcesAlreadyCataloguedWhenValidatedThenDoesNotCallExternalProvider() {
        ItemCatalogRepository itemCatalog = mock(ItemCatalogRepository.class);
        LocationAreaCatalogRepository locationCatalog = mock(LocationAreaCatalogRepository.class);
        PersistingPokemonSpeciesPort validatingPort = new PersistingPokemonSpeciesPort(external, local, itemCatalog, locationCatalog);
        PokemonSpeciesSummary completeSpecies = new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu",
                java.util.Collections.singletonList("electric"), new BaseStats(stats()), null,
                java.util.Collections.singletonList(9), java.util.Collections.singletonList(84));
        when(local.findById(25)).thenReturn(Mono.just(completeSpecies));
        when(itemCatalog.findById(4)).thenReturn(Mono.just(new ItemCatalogEntry(new ExternalResourceId(4), "poke-ball", "standard-balls")));
        when(itemCatalog.findById(132)).thenReturn(Mono.just(new ItemCatalogEntry(new ExternalResourceId(132), "oran-berry", "berries")));
        when(locationCatalog.findById(1)).thenReturn(Mono.just(new LocationAreaCatalogEntry(new ExternalResourceId(1), "test-area")));

        StepVerifier.create(validatingPort.validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1))
                .verifyComplete();

        verify(external, never()).findItemById(4);
        verify(external, never()).findItemById(132);
        verify(external, never()).findLocationAreaById(1);
        verify(external, never()).validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1);
    }

    private EnumMap<Stat, Integer> stats() {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        Arrays.stream(Stat.values()).forEach(stat -> stats.put(stat, 1));
        return stats;
    }

    private PokemonSpeciesSummary species(String name) {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        Arrays.stream(Stat.values()).forEach(stat -> stats.put(stat, 1));
        return new PokemonSpeciesSummary(new ExternalResourceId(25), name,
                java.util.Collections.singletonList("electric"), new BaseStats(stats), null,
                java.util.Collections.singletonList(9), java.util.Collections.singletonList(84));
    }
}
