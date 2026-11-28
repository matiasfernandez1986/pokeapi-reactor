package com.betwarrior.pokemon.infrastructure;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase.CapturePokemonCommand;
import com.betwarrior.pokemon.infrastructure.clock.SystemCaptureDateProvider;
import com.betwarrior.pokemon.infrastructure.identity.UuidPokemonIdGenerator;
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryPokemonRepository;
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryTrainerRepository;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InfrastructureCaptureIntegrationTest {
    @Test
    void givenRealInfrastructureAdaptersWhenCapturingPokemonThenPersistsAssignedAggregate() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        PokemonSpeciesPort speciesPort = id -> Mono.just(species(id));
        CapturePokemonUseCase useCase = new CapturePokemonUseCase(
                speciesPort,
                repository,
                new UuidPokemonIdGenerator(),
                new SystemCaptureDateProvider(),
                new InMemoryTrainerRepository());

        StepVerifier.create(useCase.capture(command()))
                .assertNext(captured -> {
                    assertThat(captured.species().id().value()).isEqualTo(54);
                    assertThat(captured.id()).isNotNull();
                    assertThat(captured.captureMetadata().capturedOn()).isNotNull();
                    assertThat(captured.location()).isEqualTo(StorageLocation.ACTIVE_TEAM);
                    assertThat(captured.slot()).isZero();
                    StepVerifier.create(repository.countByLocation(StorageLocation.ACTIVE_TEAM))
                            .expectNext(1L)
                            .verifyComplete();
                })
                .verifyComplete();
    }

    private PokemonSpecies species(int id) {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, 50);
        }
        return new PokemonSpecies(new ExternalResourceId(id), new com.betwarrior.pokemon.domain.model.stats.BaseStats(stats));
    }

    private CapturePokemonCommand command() {
        Map<Stat, Integer> ivs = new EnumMap<>(Stat.class);
        Map<Stat, Integer> evs = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            ivs.put(stat, 10);
            evs.put(stat, 0);
        }
        return new CapturePokemonCommand(
                54, 6, ivs, evs, Nature.HARDY, Gender.FEMALE, false,
                "22222222-2222-4222-8222-222222222222", 3, 14, 1, Collections.emptyList(), null);
    }
}
