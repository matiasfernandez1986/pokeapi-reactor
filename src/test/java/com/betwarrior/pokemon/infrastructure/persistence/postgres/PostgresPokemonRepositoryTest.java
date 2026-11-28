package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.TrainerId;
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
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PostgresPokemonRepositoryTest {
    @Test
    void givenPokemonWhenSavedThenBindsEveryAggregateField() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(statement);
        when(statement.bindNull(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.<Class<String>>any())).thenReturn(statement);
        when(statement.then()).thenReturn(Mono.empty());
        Pokemon pokemon = pokemon();
        PostgresPokemonRepository repository = new PostgresPokemonRepository(client);

        StepVerifier.create(repository.save(pokemon))
                .assertNext(saved -> assertThat(saved).isSameAs(pokemon))
                .verifyComplete();

        verify(client).sql(anyString());
        verify(statement).bind("baseStats", "{\"HP\":1,\"ATTACK\":1,\"DEFENSE\":1,\"SPECIAL_ATTACK\":1,\"SPECIAL_DEFENSE\":1,\"SPEED\":1}");
        verify(statement).bind("individualValues", "{\"HP\":0,\"ATTACK\":0,\"DEFENSE\":0,\"SPECIAL_ATTACK\":0,\"SPECIAL_DEFENSE\":0,\"SPEED\":0}");
        verify(statement).bind("effortValues", "{\"HP\":0,\"ATTACK\":0,\"DEFENSE\":0,\"SPECIAL_ATTACK\":0,\"SPECIAL_DEFENSE\":0,\"SPEED\":0}");
        verify(statement).bind("nature", "HARDY");
        verify(statement).bind("gender", "FEMALE");
        verify(statement).bind("shiny", true);
        verify(statement).bind("originalTrainerId", UUID.fromString("22222222-2222-4222-8222-222222222222"));
        verify(statement).bind("pokeballId", 3);
        verify(statement).bind("capturedOn", LocalDate.parse("2026-11-28"));
        verify(statement).bind("initialLevel", 14);
        verify(statement).bind("originLocationId", 1);
        verify(statement).bind("moves", "[55]");
        verify(statement).bind("equippedItemId", 132);
        verify(statement).bind("location", "BOX");
        verify(statement).bind("slot", 4);
    }

    private Pokemon pokemon() {
        Map<Stat, Integer> baseStats = new EnumMap<>(Stat.class);
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            baseStats.put(stat, 1);
            values.put(stat, 0);
        }
        return new Pokemon(
                new PokemonId(UUID.randomUUID()),
                new PokemonSpecies(new ExternalResourceId(54), new BaseStats(baseStats)),
                new IndividualValues(values),
                new EffortValues(values),
                Nature.HARDY,
                new Ability(new ExternalResourceId(6)),
                Gender.FEMALE,
                new Shiny(true),
                new CaptureMetadata(new TrainerId(UUID.fromString("22222222-2222-4222-8222-222222222222")),
                        new ExternalResourceId(3), LocalDate.parse("2026-11-28"), 14, new ExternalResourceId(1)),
                new MoveSet(Collections.singletonList(new ExternalResourceId(55))),
                new com.betwarrior.pokemon.domain.model.storage.EquippedItem(new ExternalResourceId(132)),
                StorageLocation.BOX,
                4);
    }
}
