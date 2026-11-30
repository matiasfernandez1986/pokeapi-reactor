package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.CaptureDateProvider;
import com.betwarrior.pokemon.domain.service.PokemonIdGenerator;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.TrainerRepository;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase.CapturePokemonCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CapturePokemonUseCaseTest {
    private PokemonSpeciesPort speciesPort;
    private com.betwarrior.pokemon.domain.service.StorageUnitOfWork unit;
    private com.betwarrior.pokemon.domain.service.StorageSession session;
    private PokemonIdGenerator idGenerator;
    private CaptureDateProvider captureDateProvider;
    private TrainerRepository trainerRepository;
    private CapturePokemonUseCase useCase;

    @BeforeEach
    void setUp() {
        speciesPort = Mockito.mock(PokemonSpeciesPort.class);
        unit = Mockito.mock(com.betwarrior.pokemon.domain.service.StorageUnitOfWork.class);
        session = Mockito.mock(com.betwarrior.pokemon.domain.service.StorageSession.class);
        idGenerator = Mockito.mock(PokemonIdGenerator.class);
        captureDateProvider = Mockito.mock(CaptureDateProvider.class);
        trainerRepository = Mockito.mock(TrainerRepository.class);
        useCase = new CapturePokemonUseCase(speciesPort, unit, idGenerator, captureDateProvider, trainerRepository);
        when(speciesPort.findById(25)).thenReturn(Mono.just(species()));
        when(speciesPort.validateResources(25, 9, Collections.emptyList(), null, 4, 1)).thenReturn(Mono.empty());
        Trainer trainer = new Trainer(new TrainerId(java.util.UUID.fromString("11111111-1111-4111-8111-111111111111")), "Ash");
        when(trainerRepository.findById(trainer.id())).thenReturn(Mono.just(trainer));
        when(idGenerator.nextId()).thenReturn(new PokemonId(UUID.randomUUID()));
        when(captureDateProvider.today()).thenReturn(LocalDate.parse("2026-11-28"));
        when(unit.execute(Mockito.any())).thenAnswer(invocation ->
                ((java.util.function.Function<com.betwarrior.pokemon.domain.service.StorageSession, Mono<Pokemon>>) invocation.getArgument(0)).apply(session));
        when(session.findAll()).thenReturn(reactor.core.publisher.Flux.empty());
        when(session.insert(Mockito.any(Pokemon.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    }

    @Test
    void givenAvailableTeamSlotWhenCapturedThenSavesInActiveTeam() {

        StepVerifier.create(useCase.capture(command()))
                .assertNext(pokemon -> {
                    assertThat(pokemon.location()).isEqualTo(StorageLocation.ACTIVE_TEAM);
                    assertThat(pokemon.slot()).isZero();
                    assertThat(pokemon.captureMetadata().capturedOn())
                            .isEqualTo(LocalDate.parse("2026-11-28"));
                })
                .verifyComplete();
    }

    @Test
    void givenFullTeamAndAvailableBoxSlotWhenCapturedThenSavesInBox() {
        when(session.findAll()).thenReturn(reactor.core.publisher.Flux.concat(
                reactor.core.publisher.Flux.range(0, StorageLocation.ACTIVE_TEAM.capacity())
                        .map(slot -> com.betwarrior.pokemon.support.StorageTestFixtures.pokemon(StorageLocation.ACTIVE_TEAM, slot)),
                reactor.core.publisher.Flux.range(0, 3)
                        .map(slot -> com.betwarrior.pokemon.support.StorageTestFixtures.pokemon(StorageLocation.BOX, slot))));

        StepVerifier.create(useCase.capture(command()))
                .assertNext(pokemon -> {
                    assertThat(pokemon.location()).isEqualTo(StorageLocation.BOX);
                    assertThat(pokemon.slot()).isEqualTo(3);
                })
                .verifyComplete();
    }

    @Test
    void givenFullTeamAndBoxWhenCapturedThenFailsWithDomainError() {
        when(session.findAll()).thenReturn(reactor.core.publisher.Flux.concat(
                reactor.core.publisher.Flux.range(0, StorageLocation.ACTIVE_TEAM.capacity())
                        .map(slot -> com.betwarrior.pokemon.support.StorageTestFixtures.pokemon(StorageLocation.ACTIVE_TEAM, slot)),
                reactor.core.publisher.Flux.range(0, StorageLocation.BOX.capacity())
                        .map(slot -> com.betwarrior.pokemon.support.StorageTestFixtures.pokemon(StorageLocation.BOX, slot))));

        StepVerifier.create(useCase.capture(command()))
                .expectErrorMatches(error -> error instanceof DomainException
                        && error.getMessage().equals("Storage is full: BOX"))
                .verify();
    }

    @Test
    void givenUnknownSpeciesWhenCapturedThenFailsWithDomainError() {
        when(speciesPort.findById(25)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.capture(command()))
                .expectError(DomainException.class)
                .verify();
    }

    @Test
    void givenUnknownTrainerWhenCapturedThenFailsBeforeCallingExternalCatalog() {
        when(trainerRepository.findById(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"))))
                .thenReturn(Mono.empty());

        StepVerifier.create(useCase.capture(command()))
                .expectErrorMatches(error -> error instanceof DomainException
                        && error.getMessage().startsWith("Unknown trainer id:"))
                .verify();

        verify(speciesPort, never()).validateResources(25, 9, Collections.emptyList(), null, 4, 1);
        verify(speciesPort, never()).findById(25);
    }

    @Test
    void givenOwnerDifferentFromOriginalTrainerWhenCapturedThenKeepsOwnershipSeparateFromCaptureHistory() {
        TrainerId ownerId = new TrainerId(UUID.fromString("22222222-2222-4222-8222-222222222222"));
        when(trainerRepository.findById(ownerId)).thenReturn(Mono.just(new Trainer(ownerId, "Misty")));
        when(session.findAll(ownerId)).thenReturn(reactor.core.publisher.Flux.empty());

        StepVerifier.create(useCase.capture(command(), ownerId))
                .assertNext(pokemon -> {
                    assertThat(pokemon.ownerTrainerId()).isEqualTo(ownerId);
                    assertThat(pokemon.captureMetadata().originalTrainerId())
                            .isEqualTo(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")));
                })
                .verifyComplete();
    }

    private CapturePokemonCommand command() {
        return new CapturePokemonCommand(
                25, 9, zeroes(), zeroes(), Nature.HARDY,
                Gender.MALE, false, "11111111-1111-4111-8111-111111111111", 4, 5, 1,
                Collections.emptyList(), null);
    }

    private PokemonSpecies species() {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            values.put(stat, 1);
        }
        return new PokemonSpecies(new ExternalResourceId(25), new BaseStats(values));
    }

    private Map<Stat, Integer> zeroes() {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            values.put(stat, 0);
        }
        return values;
    }
}
