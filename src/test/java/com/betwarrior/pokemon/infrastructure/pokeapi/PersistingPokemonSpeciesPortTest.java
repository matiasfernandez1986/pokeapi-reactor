package com.betwarrior.pokemon.infrastructure.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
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
    void givenCatalogMissWhenExternalLookupFailsThenPropagatesErrorWithoutSaving() {
        RuntimeException failure = new RuntimeException("PokéAPI unavailable");
        when(local.findById(25)).thenReturn(Mono.empty());
        when(external.findSummaryById(25)).thenReturn(Mono.error(failure));

        StepVerifier.create(port.findSummaryById(25)).expectErrorMatches(error -> error == failure).verify();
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
    void givenCaptureResourceIdsWhenValidatedThenDelegatesValidationToExternalProvider() {
        when(external.validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1))
                .thenReturn(Mono.empty());

        StepVerifier.create(port.validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1))
                .verifyComplete();

        verify(external).validateResources(25, 9, java.util.Collections.singletonList(84), 132, 4, 1);
    }

    private PokemonSpeciesSummary species(String name) {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        Arrays.stream(Stat.values()).forEach(stat -> stats.put(stat, 1));
        return new PokemonSpeciesSummary(new ExternalResourceId(25), name,
                java.util.Collections.singletonList("electric"), new BaseStats(stats), null);
    }
}
