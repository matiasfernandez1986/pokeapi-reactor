package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GetTeamUseCaseTest {
    private PokemonRepository repository;
    private PokemonSpeciesPort speciesPort;
    private GetTeamUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(PokemonRepository.class);
        speciesPort = Mockito.mock(PokemonSpeciesPort.class);
        useCase = new GetTeamUseCase(repository, speciesPort);
    }

    @Test
    void givenTeamMembersWhenRequestedThenReturnsSpeciesEnrichedSummariesOrderedBySlot() {
        Pokemon later = pokemon(2, 25);
        Pokemon first = pokemon(0, 1);
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM)).thenReturn(Flux.just(later, first));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.just(summary(25, "pikachu")));
        when(speciesPort.findSummaryById(1)).thenReturn(Mono.just(summary(1, "bulbasaur")));

        StepVerifier.create(useCase.get())
                .assertNext(value -> {
                    assertThat(value.pokemon()).isSameAs(first);
                    assertThat(value.species().name()).isEqualTo("bulbasaur");
                })
                .assertNext(value -> {
                    assertThat(value.pokemon()).isSameAs(later);
                    assertThat(value.species().name()).isEqualTo("pikachu");
                })
                .verifyComplete();
        verify(repository).findByLocation(StorageLocation.ACTIVE_TEAM);
    }

    @Test
    void givenOwnerWhenTeamRequestedThenLoadsOnlyThatOwnersMembers() {
        TrainerId owner = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));
        Pokemon member = pokemon(0, 25);
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM, owner)).thenReturn(Flux.just(member));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.just(summary(25, "pikachu")));
        StepVerifier.create(useCase.get(owner)).assertNext(value -> assertThat(value.pokemon()).isSameAs(member)).verifyComplete();
        verify(repository).findByLocation(StorageLocation.ACTIVE_TEAM, owner);
    }

    @Test
    void givenEmptyTeamWhenRequestedThenReturnsEmptyWithoutCallingSpeciesPort() {
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM)).thenReturn(Flux.empty());
        StepVerifier.create(useCase.get()).verifyComplete();
        verify(speciesPort, never()).findSummaryById(Mockito.anyInt());
    }

    @Test
    void givenSpeciesMissingFromCatalogueWhenRequestedThenFailsClearly() {
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM)).thenReturn(Flux.just(pokemon(0, 25)));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.get()).expectErrorMatches(e -> e instanceof DomainException
                && e.getMessage().equals("Unknown species id: 25")).verify();
    }

    @Test
    void givenFullTeamWhenRequestedThenReturnsAllSixMembersInSlotOrder() {
        java.util.List<Pokemon> members = new java.util.ArrayList<>();
        for (int slot = 5; slot >= 0; slot--) members.add(pokemon(slot, 25));
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM)).thenReturn(Flux.fromIterable(members));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.just(summary(25, "pikachu")));

        StepVerifier.create(useCase.get().collectList())
                .assertNext(results -> {
                    assertThat(results).hasSize(6);
                    assertThat(results).extracting(result -> result.pokemon().slot()).containsExactly(0, 1, 2, 3, 4, 5);
                }).verifyComplete();
    }

    @Test
    void givenSpeciesPortFailureWhenRequestedThenPropagatesFailure() {
        RuntimeException failure = new RuntimeException("catalogue unavailable");
        when(repository.findByLocation(StorageLocation.ACTIVE_TEAM)).thenReturn(Flux.just(pokemon(0, 25)));
        when(speciesPort.findSummaryById(25)).thenReturn(Mono.error(failure));

        StepVerifier.create(useCase.get()).expectErrorMatches(error -> error == failure).verify();
    }

    private Pokemon pokemon(int slot, int speciesId) {
        Map<com.betwarrior.pokemon.domain.model.stats.Stat, Integer> values = new EnumMap<>(com.betwarrior.pokemon.domain.model.stats.Stat.class);
        Map<com.betwarrior.pokemon.domain.model.stats.Stat, Integer> zeroes = new EnumMap<>(com.betwarrior.pokemon.domain.model.stats.Stat.class);
        for (com.betwarrior.pokemon.domain.model.stats.Stat stat : com.betwarrior.pokemon.domain.model.stats.Stat.values()) {
            values.put(stat, 1);
            zeroes.put(stat, 0);
        }
        return new Pokemon(new com.betwarrior.pokemon.domain.model.PokemonId(UUID.randomUUID()),
                new PokemonSpecies(new ExternalResourceId(speciesId), new com.betwarrior.pokemon.domain.model.stats.BaseStats(values)),
                new com.betwarrior.pokemon.domain.model.genetics.IndividualValues(zeroes), new com.betwarrior.pokemon.domain.model.genetics.EffortValues(zeroes),
                com.betwarrior.pokemon.domain.model.genetics.Nature.HARDY, new com.betwarrior.pokemon.domain.model.Ability(new ExternalResourceId(1)),
                com.betwarrior.pokemon.domain.model.capture.Gender.GENDERLESS, new com.betwarrior.pokemon.domain.model.capture.Shiny(false),
                new com.betwarrior.pokemon.domain.model.capture.CaptureMetadata(new com.betwarrior.pokemon.domain.model.TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                        new ExternalResourceId(4), LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)),
                new com.betwarrior.pokemon.domain.model.moves.MoveSet(Collections.emptyList()), null, StorageLocation.ACTIVE_TEAM, slot);
    }

    private PokemonSpeciesSummary summary(int id, String name) {
        Map<com.betwarrior.pokemon.domain.model.stats.Stat, Integer> values = new EnumMap<>(com.betwarrior.pokemon.domain.model.stats.Stat.class);
        for (com.betwarrior.pokemon.domain.model.stats.Stat stat : com.betwarrior.pokemon.domain.model.stats.Stat.values())
            values.put(stat, 1);
        return new PokemonSpeciesSummary(new ExternalResourceId(id), name, Collections.emptyList(),
                new com.betwarrior.pokemon.domain.model.stats.BaseStats(values), null);
    }
}
