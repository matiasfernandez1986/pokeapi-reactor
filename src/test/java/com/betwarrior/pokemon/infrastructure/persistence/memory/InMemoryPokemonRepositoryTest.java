package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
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
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryPokemonRepositoryTest {
    @Test
    void givenPokemonWhenSavedThenCountReflectsLocation() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) stats.put(s, 1);
        Pokemon p = new Pokemon(new PokemonId(UUID.randomUUID()), new PokemonSpecies(new com.betwarrior.pokemon.domain.model.ExternalResourceId(1), new BaseStats(stats)), new IndividualValues(zeroes()), new EffortValues(zeroes()), Nature.HARDY, new Ability(new com.betwarrior.pokemon.domain.model.ExternalResourceId(50)), Gender.GENDERLESS, new Shiny(false), new CaptureMetadata(new com.betwarrior.pokemon.domain.model.TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")), new com.betwarrior.pokemon.domain.model.ExternalResourceId(4), LocalDate.now(), 1, new com.betwarrior.pokemon.domain.model.ExternalResourceId(1)), new MoveSet(Collections.emptyList()), null, StorageLocation.ACTIVE_TEAM, 0);
        StepVerifier.create(repository.save(p).then(repository.countByLocation(StorageLocation.ACTIVE_TEAM))).assertNext(n -> assertThat(n).isEqualTo(1L)).verifyComplete();
    }

    @Test
    void givenPokemonInDifferentLocationsWhenQueriedThenReturnsOnlyRequestedLocation() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        Pokemon active = pokemon(StorageLocation.ACTIVE_TEAM, 0);
        Pokemon boxed = pokemon(StorageLocation.BOX, 0);
        StepVerifier.create(repository.save(active).then(repository.save(boxed)).thenMany(repository.findByLocation(StorageLocation.BOX)))
                .expectNext(boxed).verifyComplete();
    }

    @Test
    void givenPokemonWhenFoundByIdThenReturnsStoredAggregate() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        Pokemon pokemon = pokemon(StorageLocation.BOX, 0);
        StepVerifier.create(repository.save(pokemon).then(repository.findById(pokemon.id())))
                .expectNext(pokemon).verifyComplete();
    }

    @Test
    void givenUnknownIdWhenFoundThenReturnsEmpty() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        StepVerifier.create(repository.findById(new PokemonId(UUID.randomUUID()))).verifyComplete();
    }

    private Pokemon pokemon(StorageLocation location, int slot) {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) stats.put(s, 1);
        return new Pokemon(new PokemonId(UUID.randomUUID()), new PokemonSpecies(new com.betwarrior.pokemon.domain.model.ExternalResourceId(1), new BaseStats(stats)),
                new IndividualValues(zeroes()), new EffortValues(zeroes()), Nature.HARDY, new Ability(new com.betwarrior.pokemon.domain.model.ExternalResourceId(1)),
                Gender.GENDERLESS, new Shiny(false), new CaptureMetadata(new com.betwarrior.pokemon.domain.model.TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                new com.betwarrior.pokemon.domain.model.ExternalResourceId(4), LocalDate.now(), 1, new com.betwarrior.pokemon.domain.model.ExternalResourceId(1)),
                new MoveSet(Collections.emptyList()), null, location, slot);
    }

    private Map<Stat, Integer> zeroes() {
        EnumMap<Stat, Integer> result = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) result.put(s, 0);
        return result;
    }
}
