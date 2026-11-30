package com.betwarrior.pokemon.infrastructure.persistence.postgres;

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
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PostgresPokemonRepositoryTest {
    @Test
    void givenOwnerWhenFindingPokemonByIdThenAddsOwnerPredicate() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any())).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any())).thenReturn(rows);
        when(rows.one()).thenReturn(Mono.empty());
        TrainerId owner = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));

        StepVerifier.create(new PostgresPokemonRepository(client).findById(new PokemonId(UUID.randomUUID()), owner))
                .verifyComplete();
        verify(client).sql(org.mockito.ArgumentMatchers.contains("owner_trainer_id = :owner"));
        verify(statement).bind("owner", owner.value());
    }

    @Test
    void givenOwnerWhenListingLocationThenAddsOwnerPredicate() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any())).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any())).thenReturn(rows);
        when(rows.all()).thenReturn(Flux.empty());
        TrainerId owner = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));

        StepVerifier.create(new PostgresPokemonRepository(client).findByLocation(StorageLocation.BOX, owner))
                .verifyComplete();
        verify(client).sql(org.mockito.ArgumentMatchers.contains("owner_trainer_id = :owner"));
        verify(statement).bind("owner", owner.value());
    }

    @Test
    void givenPokemonLocationWhenCountedThenUsesLocationFilter() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Long> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("location", "BOX")).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<java.util.function.Function<Row, Long>>any()))
                .thenReturn(rows);
        when(rows.one()).thenReturn(Mono.just(2L));

        StepVerifier.create(new PostgresPokemonRepository(client).countByLocation(StorageLocation.BOX))
                .expectNext(2L).verifyComplete();

        verify(client).sql(org.mockito.ArgumentMatchers.contains("COUNT(*)"));
        verify(statement).bind("location", "BOX");
        org.mockito.ArgumentCaptor<java.util.function.Function<Row, Long>> rowMapper =
                org.mockito.ArgumentCaptor.forClass(java.util.function.Function.class);
        verify(statement).map(rowMapper.capture());
        Row row = mock(Row.class);
        when(row.get("total", Long.class)).thenReturn(2L);
        assertThat(rowMapper.getValue().apply(row)).isEqualTo(2L);
    }

    @Test
    void givenPokemonIdWhenFoundThenQueriesAndRehydratesTheStoredAggregate() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        Pokemon expected = pokemon();
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("id", expected.id().value())).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any())).thenReturn(rows);
        when(rows.one()).thenReturn(Mono.just(expected));

        StepVerifier.create(new PostgresPokemonRepository(client).findById(expected.id()))
                .expectNext(expected).verifyComplete();

        verify(client).sql(org.mockito.ArgumentMatchers.contains("WHERE id = :id"));
        verify(statement).bind("id", expected.id().value());
    }

    @Test
    void givenStoredPokemonWhenReadByLocationThenRehydratesOwnedAndSpeciesData() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("location", "BOX")).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any()))
                .thenReturn(rows);
        Pokemon expected = pokemon();
        when(rows.all()).thenReturn(Flux.just(expected));
        PostgresPokemonRepository repository = new PostgresPokemonRepository(client);

        StepVerifier.create(repository.findByLocation(StorageLocation.BOX)).expectNext(expected).verifyComplete();

        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, Pokemon>> rowMapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        verify(statement).map(rowMapper.capture());
        Row row = storedPokemonRow(expected, 132);
        Pokemon mapped = rowMapper.getValue().apply(row, mock(RowMetadata.class));
        assertThat(mapped.id()).isEqualTo(expected.id());
        assertThat(mapped.species().baseStats().asMap()).isEqualTo(expected.species().baseStats().asMap());
        assertThat(mapped.individualValues().asMap()).isEqualTo(expected.individualValues().asMap());
        assertThat(mapped.effortValues().asMap()).isEqualTo(expected.effortValues().asMap());
        assertThat(mapped.moves().moves()).isEqualTo(expected.moves().moves());
        assertThat(mapped.equippedItem().id()).isEqualTo(expected.equippedItem().id());
        assertThat(mapped.captureMetadata().capturedOn()).isEqualTo(expected.captureMetadata().capturedOn());
        assertThat(mapped.location()).isEqualTo(expected.location());
        assertThat(mapped.slot()).isEqualTo(expected.slot());
    }

    @Test
    void givenStoredPokemonWithoutEquippedItemWhenRehydratedThenKeepsItemEmpty() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("location", "BOX")).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any()))
                .thenReturn(rows);
        when(rows.all()).thenReturn(Flux.empty());
        PostgresPokemonRepository repository = new PostgresPokemonRepository(client);
        repository.findByLocation(StorageLocation.BOX);
        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, Pokemon>> rowMapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        verify(statement).map(rowMapper.capture());

        Pokemon mapped = rowMapper.getValue().apply(storedPokemonRow(pokemon(), null), mock(RowMetadata.class));
        assertThat(mapped.equippedItem()).isNull();
    }

    @Test
    void givenMalformedStoredPokemonJsonWhenRehydratedThenReportsPersistenceDataFailure() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<Pokemon> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("location", "BOX")).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Pokemon>>any()))
                .thenReturn(rows);
        when(rows.all()).thenReturn(Flux.empty());
        PostgresPokemonRepository repository = new PostgresPokemonRepository(client);
        repository.findByLocation(StorageLocation.BOX);
        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, Pokemon>> rowMapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        verify(statement).map(rowMapper.capture());
        Row row = storedPokemonRow(pokemon(), null);
        when(row.get("base_stats", String.class)).thenReturn("bad-json");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> rowMapper.getValue().apply(row, mock(RowMetadata.class)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Could not deserialize Pokemon data");
    }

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
        verify(statement).bind("ownerTrainerId", pokemon.ownerTrainerId().value());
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

    private Row storedPokemonRow(Pokemon pokemon, Integer itemId) {
        Row row = mock(Row.class);
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            when(row.get("base_stats", String.class)).thenReturn(mapper.writeValueAsString(pokemon.species().baseStats().asMap()));
            when(row.get("individual_values", String.class)).thenReturn(mapper.writeValueAsString(pokemon.individualValues().asMap()));
            when(row.get("effort_values", String.class)).thenReturn(mapper.writeValueAsString(pokemon.effortValues().asMap()));
            when(row.get("moves", String.class)).thenReturn(mapper.writeValueAsString(Collections.singletonList(55)));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new AssertionError(exception);
        }
        when(row.get("id", UUID.class)).thenReturn(pokemon.id().value());
        when(row.get("owner_trainer_id", UUID.class)).thenReturn(pokemon.ownerTrainerId().value());
        when(row.get("species_id", Integer.class)).thenReturn(pokemon.species().id().value());
        when(row.get("equipped_item_id", Integer.class)).thenReturn(itemId);
        when(row.get("nature", String.class)).thenReturn(pokemon.nature().name());
        when(row.get("ability_id", Integer.class)).thenReturn(pokemon.ability().id().value());
        when(row.get("gender", String.class)).thenReturn(pokemon.gender().name());
        when(row.get("shiny", Boolean.class)).thenReturn(pokemon.shiny().isShiny());
        when(row.get("original_trainer_id", UUID.class)).thenReturn(pokemon.captureMetadata().originalTrainerId().value());
        when(row.get("pokeball_id", Integer.class)).thenReturn(pokemon.captureMetadata().pokeballId().value());
        when(row.get("captured_on", LocalDate.class)).thenReturn(pokemon.captureMetadata().capturedOn());
        when(row.get("initial_level", Integer.class)).thenReturn(pokemon.captureMetadata().initialLevel());
        when(row.get("origin_location_id", Integer.class)).thenReturn(pokemon.captureMetadata().originLocationId().value());
        when(row.get("location", String.class)).thenReturn(pokemon.location().name());
        when(row.get("slot", Integer.class)).thenReturn(pokemon.slot());
        return row;
    }
}
