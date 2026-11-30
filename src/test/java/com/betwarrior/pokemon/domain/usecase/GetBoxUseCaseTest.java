package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class GetBoxUseCaseTest {
    @Test
    void givenOwnerWhenBoxRequestedThenQueriesOnlyThatOwnersCollection() {
        PokemonRepository repository = Mockito.mock(PokemonRepository.class);
        TrainerId owner = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));
        Pokemon pokemon = pokemon(0);
        when(repository.findByLocation(StorageLocation.BOX, owner)).thenReturn(Flux.just(pokemon));
        StepVerifier.create(new GetBoxUseCase(repository).get(owner)).expectNext(pokemon).verifyComplete();
        Mockito.verify(repository).findByLocation(StorageLocation.BOX, owner);
    }

    @Test
    void givenBoxMembersWhenRequestedThenReturnsThemOrderedBySlot() {
        PokemonRepository repository = Mockito.mock(PokemonRepository.class);
        Pokemon first = pokemon(1), second = pokemon(3);
        when(repository.findByLocation(StorageLocation.BOX)).thenReturn(Flux.just(second, first));
        StepVerifier.create(new GetBoxUseCase(repository).get())
                .assertNext(value -> assertThat(value).isSameAs(first))
                .assertNext(value -> assertThat(value).isSameAs(second)).verifyComplete();
    }

    private Pokemon pokemon(int slot) {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class), zeroes = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            values.put(stat, 1);
            zeroes.put(stat, 0);
        }
        return new Pokemon(new PokemonId(UUID.randomUUID()), new PokemonSpecies(new ExternalResourceId(1), new BaseStats(values)),
                new IndividualValues(zeroes), new EffortValues(zeroes), Nature.HARDY, new Ability(new ExternalResourceId(1)),
                Gender.GENDERLESS, new Shiny(false), new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                new ExternalResourceId(4), LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)), new MoveSet(Collections.emptyList()), null,
                StorageLocation.BOX, slot);
    }
}
