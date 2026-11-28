package com.betwarrior.pokemon.infrastructure;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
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
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryPokemonSpeciesRepository;
import com.betwarrior.pokemon.infrastructure.pokeapi.PersistingPokemonSpeciesPort;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InfrastructureCaptureIntegrationTest {
    @Test
    void givenRemoteSpeciesWhenCapturingThenStoresTranslatedCatalogForLaterLocalReads() {
        InMemoryPokemonSpeciesRepository speciesRepository = new InMemoryPokemonSpeciesRepository();
        java.util.concurrent.atomic.AtomicInteger externalCalls = new java.util.concurrent.atomic.AtomicInteger();
        PokemonSpeciesPort external = new PokemonSpeciesPort() {
            @Override
            public Mono<PokemonSpecies> findById(int id) {
                throw new UnsupportedOperationException("summary lookup is used by the decorator");
            }

            @Override
            public Mono<PokemonSpeciesSummary> findSummaryById(int id) {
                externalCalls.incrementAndGet();
                return Mono.just(summary(id));
            }

            @Override
            public Mono<ItemCatalogEntry> findItemById(int id) {
                return Mono.just(new ItemCatalogEntry(new ExternalResourceId(id), "poke-ball", "standard-balls"));
            }

            @Override
            public Mono<LocationAreaCatalogEntry> findLocationAreaById(int id) {
                return Mono.just(new LocationAreaCatalogEntry(new ExternalResourceId(id), "test-area"));
            }
        };
        PokemonSpeciesPort port = new PersistingPokemonSpeciesPort(external, speciesRepository);
        CapturePokemonUseCase useCase = new CapturePokemonUseCase(port, new InMemoryPokemonRepository(),
                new UuidPokemonIdGenerator(), new SystemCaptureDateProvider(), new InMemoryTrainerRepository());

        StepVerifier.create(useCase.capture(command())
                        .flatMap(captured -> port.findSummaryById(captured.species().id().value())))
                .assertNext(local -> {
                    assertThat(local.name()).isEqualTo("species-54");
                    assertThat(local.baseStats().get(Stat.SPEED)).isEqualTo(50);
                }).verifyComplete();
        assertThat(externalCalls).hasValue(1);
    }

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

    private PokemonSpeciesSummary summary(int id) {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) stats.put(stat, 50);
        return new PokemonSpeciesSummary(new ExternalResourceId(id), "species-" + id,
                Collections.singletonList("electric"), new com.betwarrior.pokemon.domain.model.stats.BaseStats(stats),
                "https://img.test/" + id + ".png", Collections.singletonList(6), Collections.singletonList(33));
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
