package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.TrainerId;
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

    @Test
    void givenTwoOwnersUsingSameSlotsWhenQueriedThenCollectionsRemainIndependent() {
        InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
        TrainerId ash = trainer("11111111-1111-4111-8111-111111111111");
        TrainerId misty = trainer("22222222-2222-4222-8222-222222222222");
        Pokemon ashPokemon = pokemon(StorageLocation.ACTIVE_TEAM, 0, ash);
        Pokemon mistyPokemon = pokemon(StorageLocation.ACTIVE_TEAM, 0, misty);

        StepVerifier.create(repository.save(ashPokemon).then(repository.save(mistyPokemon))
                        .thenMany(repository.findByLocation(StorageLocation.ACTIVE_TEAM, ash)))
                .expectNext(ashPokemon).verifyComplete();
        StepVerifier.create(repository.findByLocation(StorageLocation.ACTIVE_TEAM, misty))
                .expectNext(mistyPokemon).verifyComplete();
        StepVerifier.create(repository.findById(ashPokemon.id(), misty)).verifyComplete();
    }

    private Pokemon pokemon(StorageLocation location, int slot) {
        return pokemon(location, slot, trainer("11111111-1111-4111-8111-111111111111"));
    }

    private Pokemon pokemon(StorageLocation location, int slot, TrainerId owner) {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) stats.put(s, 1);
        return new Pokemon(new PokemonId(UUID.randomUUID()), owner, new PokemonSpecies(new com.betwarrior.pokemon.domain.model.ExternalResourceId(1), new BaseStats(stats)),
                new IndividualValues(zeroes()), new EffortValues(zeroes()), Nature.HARDY, new Ability(new com.betwarrior.pokemon.domain.model.ExternalResourceId(1)),
                Gender.GENDERLESS, new Shiny(false), new CaptureMetadata(new com.betwarrior.pokemon.domain.model.TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                new com.betwarrior.pokemon.domain.model.ExternalResourceId(4), LocalDate.now(), 1, new com.betwarrior.pokemon.domain.model.ExternalResourceId(1)),
                new MoveSet(Collections.emptyList()), null, location, slot);
    }

    private TrainerId trainer(String id) { return new TrainerId(UUID.fromString(id)); }

    private Map<Stat, Integer> zeroes() {
        EnumMap<Stat, Integer> result = new EnumMap<>(Stat.class);
        for (Stat s : Stat.values()) result.put(s, 0);
        return result;
    }
}
