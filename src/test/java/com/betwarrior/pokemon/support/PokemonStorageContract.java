package com.betwarrior.pokemon.support;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonStorageService;
import com.betwarrior.pokemon.domain.service.StorageUnitOfWork;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Signal;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.UUID;

import static com.betwarrior.pokemon.domain.model.storage.StorageLocation.ACTIVE_TEAM;
import static com.betwarrior.pokemon.domain.model.storage.StorageLocation.BOX;
import static com.betwarrior.pokemon.support.StorageTestFixtures.pokemon;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the same storage invariants against both actual repository implementations.
 */
public abstract class PokemonStorageContract {
    private final PokemonStorageService rules = new PokemonStorageService();

    protected abstract PokemonRepository storageRepository();

    protected abstract StorageUnitOfWork storageUnitOfWork();

    private Mono<Pokemon> move(PokemonRepository repository, PokemonId id, StorageLocation destination) {
        return storageUnitOfWork().execute(session -> session.findById(id)
                .flatMap(pokemon -> session.findAll().collectList()
                        .map(occupants -> rules.move(pokemon, destination, occupants))
                        .flatMap(session::update)));
    }

    private Mono<Pokemon> capture(PokemonRepository repository, Pokemon pokemon) {
        return storageUnitOfWork().execute(session -> session.findAll().collectList()
                .map(occupants -> rules.assignCapture(pokemon, occupants))
                .flatMap(session::insert));
    }

    @ParameterizedTest
    @EnumSource(StorageLocation.class)
    void givenGapWhenMovedThenPreservesAggregateAndUsesFirstFreeSlot(StorageLocation destination) {
        PokemonRepository repository = storageRepository();
        StorageLocation source = other(destination);
        Pokemon moving = pokemon(source, 4);
        Pokemon first = pokemon(destination, 0);
        Pokemon third = pokemon(destination, 2);
        StepVerifier.create(repository.save(first).then(repository.save(third)).then(repository.save(moving))
                        .then(move(repository, moving.id(), destination)))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison()
                        .isEqualTo(moving.withLocation(destination, 1))).verifyComplete();
        StepVerifier.create(repository.findById(moving.id()))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison()
                        .isEqualTo(moving.withLocation(destination, 1))).verifyComplete();
        StepVerifier.create(repository.findByLocation(destination).map(Pokemon::slot).collectList())
                .assertNext(slots -> assertThat(slots).containsExactly(0, 1, 2)).verifyComplete();
        StepVerifier.create(repository.countByLocation(source)).expectNext(0L).verifyComplete();
    }

    @ParameterizedTest
    @EnumSource(StorageLocation.class)
    void givenFullDestinationWhenMovedThenRejectsAndPreservesSource(StorageLocation destination) {
        PokemonRepository repository = storageRepository();
        Pokemon moving = pokemon(other(destination), 0);
        StepVerifier.create(fill(destination, destination.capacity()).then(repository.save(moving))
                        .then(move(repository, moving.id(), destination)))
                .expectErrorMessage("Storage is full: " + destination).verify();
        StepVerifier.create(repository.findById(moving.id()))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison().isEqualTo(moving)).verifyComplete();
    }

    @Test
    void givenSameLocationWhenMovedThenRejectsWithoutReordering() {
        PokemonRepository repository = storageRepository();
        Pokemon moving = pokemon(BOX, 4);
        StepVerifier.create(repository.save(moving).then(move(repository, moving.id(), BOX)))
                .expectErrorMessage("Pokemon is already in BOX").verify();
        StepVerifier.create(repository.findById(moving.id()))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison().isEqualTo(moving)).verifyComplete();
    }

    @Test
    void givenUnknownPokemonWhenMovedThenReturnsEmpty() {
        StepVerifier.create(move(storageRepository(), new PokemonId(UUID.randomUUID()), BOX)).verifyComplete();
    }

    @Test
    void givenFailureAfterInsertWhenTransactionEndsThenDiscardsWrite() {
        PokemonRepository repository = storageRepository();
        Pokemon candidate = pokemon(ACTIVE_TEAM, 0);
        StepVerifier.create(storageUnitOfWork().execute(session -> session.insert(candidate)
                        .then(Mono.<Pokemon>error(new IllegalStateException("abort")))))
                .expectErrorMessage("abort").verify();
        StepVerifier.create(repository.findById(candidate.id())).verifyComplete();
    }

    @Test
    void givenSlotFreedByMoveWhenCapturedThenReusesGap() {
        PokemonRepository repository = storageRepository();
        Pokemon moving = pokemon(ACTIVE_TEAM, 0);
        Pokemon captured = pokemon(ACTIVE_TEAM, 0);
        StepVerifier.create(repository.save(moving).then(repository.save(pokemon(ACTIVE_TEAM, 1)))
                        .then(move(repository, moving.id(), BOX)).then(capture(repository, captured)))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison()
                        .isEqualTo(captured.withLocation(ACTIVE_TEAM, 0))).verifyComplete();
    }

    @Test
    void givenFullTeamAndBoxGapWhenCapturedThenUsesFirstFreeBoxSlot() {
        PokemonRepository repository = storageRepository();
        Pokemon captured = pokemon(ACTIVE_TEAM, 0);
        StepVerifier.create(fill(ACTIVE_TEAM, 6).then(repository.save(pokemon(BOX, 0)))
                        .then(repository.save(pokemon(BOX, 2))).then(capture(repository, captured)))
                .assertNext(actual -> assertThat(actual).usingRecursiveComparison()
                        .isEqualTo(captured.withLocation(BOX, 1))).verifyComplete();
    }

    @Test
    void givenFullStorageWhenCapturedThenRejectsWithoutInsertion() {
        PokemonRepository repository = storageRepository();
        Pokemon captured = pokemon(ACTIVE_TEAM, 0);
        StepVerifier.create(fill(ACTIVE_TEAM, 6).then(fill(BOX, 30)).then(capture(repository, captured)))
                .expectErrorMessage("Storage is full: BOX").verify();
        StepVerifier.create(repository.findById(captured.id())).verifyComplete();
    }

    @ParameterizedTest
    @EnumSource(StorageLocation.class)
    void givenOneFreeSlotWhenTwoMovesCompeteThenOnlyOneSucceeds(StorageLocation destination) {
        PokemonRepository repository = storageRepository();
        Pokemon first = pokemon(other(destination), 0);
        Pokemon second = pokemon(other(destination), 1);
        StepVerifier.create(fill(destination, destination.capacity() - 1).then(repository.save(first))
                        .then(repository.save(second)).thenMany(Flux.merge(
                                move(repository, first.id(), destination).subscribeOn(Schedulers.parallel()).materialize(),
                                move(repository, second.id(), destination).subscribeOn(Schedulers.parallel()).materialize()))
                        .collectList())
                .assertNext(results -> {
                    assertThat(results.stream().filter(Signal::isOnNext).count()).isEqualTo(1);
                    assertThat(results.stream().filter(Signal::isOnError).count()).isEqualTo(1);
                    results.stream().filter(Signal::isOnError).forEach(result ->
                            assertThat(result.getThrowable()).isInstanceOf(DomainException.class));
                }).expectComplete().verify(Duration.ofSeconds(20));
        StepVerifier.create(repository.countByLocation(destination))
                .expectNext((long) destination.capacity()).verifyComplete();
        StepVerifier.create(repository.countByLocation(other(destination))).expectNext(1L).verifyComplete();
    }

    @Test
    void givenSamePokemonWhenTwoMovesCompeteThenSecondMoveIsRedundant() {
        PokemonRepository repository = storageRepository();
        Pokemon moving = pokemon(BOX, 0);
        StepVerifier.create(repository.save(moving).thenMany(Flux.merge(
                                move(repository, moving.id(), ACTIVE_TEAM).subscribeOn(Schedulers.parallel()).materialize(),
                                move(repository, moving.id(), ACTIVE_TEAM).subscribeOn(Schedulers.parallel()).materialize()))
                        .collectList())
                .assertNext(results -> {
                    assertThat(results.stream().filter(Signal::isOnNext).count()).isEqualTo(1);
                    assertThat(results.stream().filter(Signal::isOnError).count()).isEqualTo(1);
                    results.stream().filter(Signal::isOnError).forEach(result ->
                            assertThat(result.getThrowable()).hasMessage("Pokemon is already in ACTIVE_TEAM"));
                }).expectComplete().verify(Duration.ofSeconds(20));
    }

    @Test
    void givenTwoFreeSlotsWhenCaptureAndMoveCompeteThenUseDistinctSlots() {
        PokemonRepository repository = storageRepository();
        Pokemon moving = pokemon(BOX, 0);
        Pokemon captured = pokemon(ACTIVE_TEAM, 0);
        StepVerifier.create(fill(ACTIVE_TEAM, 4).then(repository.save(moving)).thenMany(Flux.merge(
                                move(repository, moving.id(), ACTIVE_TEAM).subscribeOn(Schedulers.parallel()),
                                capture(repository, captured).subscribeOn(Schedulers.parallel())))
                        .map(Pokemon::slot).collectList())
                .assertNext(slots -> assertThat(slots).containsExactlyInAnyOrder(4, 5))
                .expectComplete().verify(Duration.ofSeconds(20));
        StepVerifier.create(repository.countByLocation(ACTIVE_TEAM)).expectNext(6L).verifyComplete();
    }

    private Mono<Void> fill(StorageLocation location, int count) {
        return Flux.range(0, count).concatMap(slot -> storageRepository().save(pokemon(location, slot))).then();
    }

    private StorageLocation other(StorageLocation location) {
        return location == ACTIVE_TEAM ? BOX : ACTIVE_TEAM;
    }
}
