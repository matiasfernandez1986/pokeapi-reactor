package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.StorageSession;
import com.betwarrior.pokemon.domain.service.StorageUnitOfWork;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.function.Function;

import static com.betwarrior.pokemon.support.StorageTestFixtures.pokemon;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MovePokemonUseCaseTest {
    private final StorageUnitOfWork unit = mock(StorageUnitOfWork.class);
    private final StorageSession session = mock(StorageSession.class);
    private final MovePokemonUseCase useCase = new MovePokemonUseCase(unit);
    private final PokemonId id = new PokemonId(UUID.randomUUID());

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        when(unit.execute(any())).thenAnswer(invocation ->
                ((Function<StorageSession, Mono<Pokemon>>) invocation.getArgument(0)).apply(session));
    }

    @Test
    void givenTransferWhenSubscribedThenReadsDecidesAndUpdatesWithinUnitOfWork() {
        Pokemon current = pokemon(StorageLocation.BOX, 2);
        Pokemon moved = current.withLocation(StorageLocation.ACTIVE_TEAM, 0);
        when(session.findById(id)).thenReturn(Mono.just(current));
        when(session.findAll()).thenReturn(Flux.just(current));
        when(session.update(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        Mono<Pokemon> result = useCase.move(id, StorageLocation.ACTIVE_TEAM);
        verifyNoInteractions(unit);
        StepVerifier.create(result).assertNext(actual -> assertThat(actual)
                .usingRecursiveComparison().isEqualTo(moved)).verifyComplete();
        org.mockito.ArgumentCaptor<Pokemon> saved = org.mockito.ArgumentCaptor.forClass(Pokemon.class);
        verify(session).update(saved.capture());
        assertThat(saved.getValue()).usingRecursiveComparison().isEqualTo(moved);
    }

    @Test
    void givenUnknownPokemonWhenMovedThenReturnsNotFound() {
        when(session.findById(id)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.move(id, StorageLocation.BOX))
                .expectError(PokemonNotFoundException.class).verify();
        verify(session, never()).update(any());
    }

    @Test
    void givenFullDestinationWhenMovedThenPropagatesDomainError() {
        Pokemon current = pokemon(StorageLocation.BOX, 0);
        when(session.findById(id)).thenReturn(Mono.just(current));
        when(session.findAll()).thenReturn(Flux.concat(Flux.just(current),
                Flux.range(0, StorageLocation.ACTIVE_TEAM.capacity())
                        .map(slot -> pokemon(StorageLocation.ACTIVE_TEAM, slot))));
        StepVerifier.create(useCase.move(id, StorageLocation.ACTIVE_TEAM))
                .expectErrorMessage("Storage is full: ACTIVE_TEAM").verify();
        verify(session, never()).update(any());
    }

    @Test
    void givenPersistenceFailureWhenMovedThenPreservesFailure() {
        Pokemon current = pokemon(StorageLocation.BOX, 0);
        IllegalStateException error = new IllegalStateException("storage unavailable");
        when(session.findById(id)).thenReturn(Mono.just(current));
        when(session.findAll()).thenReturn(Flux.just(current));
        when(session.update(any())).thenReturn(Mono.error(error));
        StepVerifier.create(useCase.move(id, StorageLocation.ACTIVE_TEAM))
                .expectErrorMatches(actual -> actual == error).verify();
    }
}
