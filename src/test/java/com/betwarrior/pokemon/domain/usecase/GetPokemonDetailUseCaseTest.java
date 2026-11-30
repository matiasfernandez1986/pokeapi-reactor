package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import com.betwarrior.pokemon.domain.model.exception.SpeciesEnrichmentUnavailableException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetPokemonDetailUseCaseTest {
    private PokemonRepository repository;
    private PokemonSpeciesPort speciesPort;
    private GetPokemonDetailUseCase useCase;
    private Pokemon pokemon;
    private PokemonId id;

    @BeforeEach
    void setUp() {
        repository = mock(PokemonRepository.class);
        speciesPort = mock(PokemonSpeciesPort.class);
        useCase = new GetPokemonDetailUseCase(repository, speciesPort);
        id = new PokemonId(UUID.randomUUID());
        pokemon = pokemon(id);
        when(repository.findById(id)).thenReturn(Mono.just(pokemon));
    }

    @Test
    void givenSpeciesAvailableWhenDetailRequestedThenReturnsOwnedAndSpeciesData() {
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.just(summary()));
        StepVerifier.create(useCase.get(id))
                .assertNext(detail -> {
                    assertThat(detail.pokemon()).isSameAs(pokemon);
                    assertThat(detail.species()).hasValueSatisfying(species -> {
                        assertThat(species.name()).isEqualTo("pikachu");
                        assertThat(species.types()).containsExactly("electric");
                    });
                }).verifyComplete();
    }

    @Test
    void givenSpeciesLookupFailsWhenDetailRequestedThenReturnsOwnedDataWithoutEnrichment() {
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.error(
                new SpeciesEnrichmentUnavailableException(25, new IllegalStateException("remote unavailable"))));
        StepVerifier.create(useCase.get(id))
                .assertNext(detail -> {
                    assertThat(detail.pokemon()).isSameAs(pokemon);
                    assertThat(detail.species()).isEmpty();
                }).verifyComplete();
    }

    @Test
    void givenLocalCatalogueFailureWhenDetailRequestedThenPropagatesFailure() {
        IllegalStateException failure = new IllegalStateException("local database unavailable");
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.error(failure));
        StepVerifier.create(useCase.get(id)).expectErrorMatches(error -> error == failure).verify();
    }

    @Test
    void givenSpeciesMissingWhenDetailRequestedThenReturnsOwnedDataWithoutEnrichment() {
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.get(id)).assertNext(detail -> assertThat(detail.species()).isEmpty()).verifyComplete();
    }

    @Test
    void givenPokemonDoesNotExistWhenDetailRequestedThenReturnsNotFoundError() {
        when(repository.findById(id)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.get(id)).expectError(PokemonNotFoundException.class).verify();
    }

    @Test
    void givenOwnerWhenDetailRequestedThenLooksUpPokemonWithinThatCollection() {
        TrainerId owner = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));
        when(repository.findById(id, owner)).thenReturn(Mono.just(pokemon));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.just(summary()));
        StepVerifier.create(useCase.get(id, owner)).assertNext(detail -> assertThat(detail.pokemon()).isSameAs(pokemon)).verifyComplete();
    }

    @Test
    void givenPokemonBelongsToDifferentOwnerWhenDetailRequestedThenReturnsNotFound() {
        TrainerId owner = new TrainerId(UUID.fromString("22222222-2222-4222-8222-222222222222"));
        when(repository.findById(id, owner)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.get(id, owner)).expectError(PokemonNotFoundException.class).verify();
    }

    private PokemonSpeciesSummary summary() {
        return new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu", Collections.singletonList("electric"),
                new BaseStats(stats(1)), null);
    }

    private Pokemon pokemon(PokemonId pokemonId) {
        return new Pokemon(pokemonId, new PokemonSpecies(new ExternalResourceId(25), new BaseStats(stats(1))),
                new IndividualValues(stats(0)), new EffortValues(stats(0)), Nature.HARDY,
                new Ability(new ExternalResourceId(9)), Gender.GENDERLESS, new Shiny(false),
                new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                        new ExternalResourceId(4), LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)),
                new MoveSet(Collections.emptyList()), null, StorageLocation.BOX, 0);
    }

    private Map<Stat, Integer> stats(int value) {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) values.put(stat, value);
        return values;
    }
}
