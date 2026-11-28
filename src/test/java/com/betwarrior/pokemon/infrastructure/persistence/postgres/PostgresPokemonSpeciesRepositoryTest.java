package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Collections;
import java.util.function.BiFunction;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PostgresPokemonSpeciesRepositoryTest {
    @Test
    void givenStoredSpeciesWhenReadThenMapsCatalogFields() throws Exception {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<PokemonSpeciesSummary> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("id", 25)).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, PokemonSpeciesSummary>>any()))
                .thenReturn(rows);
        PokemonSpeciesSummary expected = species();
        when(rows.one()).thenReturn(Mono.just(expected));
        PostgresPokemonSpeciesRepository repository = new PostgresPokemonSpeciesRepository(client);

        StepVerifier.create(repository.findById(25)).expectNext(expected).verifyComplete();

        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, PokemonSpeciesSummary>> mapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        verify(statement).map(mapper.capture());
        Row row = mock(Row.class);
        when(row.get("id", Integer.class)).thenReturn(25);
        when(row.get("name", String.class)).thenReturn("pikachu");
        when(row.get("types", String.class)).thenReturn("[\"electric\"]");
        when(row.get("base_stats", String.class)).thenReturn(new ObjectMapper().writeValueAsString(values()));
        when(row.get("front_default_sprite", String.class)).thenReturn("https://img.test/25.png");
        when(row.get("ability_ids", String.class)).thenReturn("[9]");
        when(row.get("move_ids", String.class)).thenReturn("[84]");
        PokemonSpeciesSummary mapped = mapper.getValue().apply(row, mock(RowMetadata.class));
        org.assertj.core.api.Assertions.assertThat(mapped.name()).isEqualTo("pikachu");
        org.assertj.core.api.Assertions.assertThat(mapped.types()).containsExactly("electric");
        org.assertj.core.api.Assertions.assertThat(mapped.baseStats().get(Stat.SPEED)).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(mapped.frontDefaultSprite()).isEqualTo("https://img.test/25.png");
        org.assertj.core.api.Assertions.assertThat(mapped.abilityIds()).containsExactly(9);
        org.assertj.core.api.Assertions.assertThat(mapped.moveIds()).containsExactly(84);
    }

    @Test
    void givenMalformedStoredJsonWhenMappedThenWrapsDeserializationFailure() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        org.springframework.r2dbc.core.RowsFetchSpec<PokemonSpeciesSummary> rows = mock(org.springframework.r2dbc.core.RowsFetchSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind("id", 25)).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, PokemonSpeciesSummary>>any()))
                .thenReturn(rows);
        when(rows.one()).thenReturn(Mono.empty());
        PostgresPokemonSpeciesRepository repository = new PostgresPokemonSpeciesRepository(client);
        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, PokemonSpeciesSummary>> mapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        repository.findById(25);
        verify(statement).map(mapper.capture());

        Row row = mock(Row.class);
        when(row.get("id", Integer.class)).thenReturn(25);
        when(row.get("name", String.class)).thenReturn("pikachu");
        when(row.get("types", String.class)).thenReturn("not-json");
        when(row.get("base_stats", String.class)).thenReturn("{}");
        when(row.get("front_default_sprite", String.class)).thenReturn(null);
        when(row.get("ability_ids", String.class)).thenReturn("[]");
        when(row.get("move_ids", String.class)).thenReturn("[]");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> mapper.getValue().apply(row, mock(RowMetadata.class)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Could not deserialize Pokemon species data");
    }

    @Test
    void givenSpeciesWhenSavedThenBindsPortableCatalogFields() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), any())).thenReturn(statement);
        when(statement.then()).thenReturn(Mono.empty());
        PokemonSpeciesSummary species = species();
        PostgresPokemonSpeciesRepository repository = new PostgresPokemonSpeciesRepository(client);

        StepVerifier.create(repository.save(species)).expectNext(species).verifyComplete();

        verify(client).sql(org.mockito.ArgumentMatchers.contains("ON CONFLICT (id) DO UPDATE"));
        verify(statement).bind("id", 25);
        verify(statement).bind("name", "pikachu");
        verify(statement).bind("types", "[\"electric\"]");
        verify(statement).bind("sprite", "https://img.test/25.png");
        verify(statement).bind("abilityIds", "[]");
        verify(statement).bind("moveIds", "[]");
    }

    @Test
    void givenSpeciesWithoutSpriteWhenSavedThenBindsNullSprite() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), any())).thenReturn(statement);
        when(statement.bindNull(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.<Class<String>>any()))
                .thenReturn(statement);
        when(statement.then()).thenReturn(Mono.empty());

        StepVerifier.create(new PostgresPokemonSpeciesRepository(client).save(speciesWithoutSprite()))
                .expectNextMatches(value -> value.frontDefaultSprite() == null).verifyComplete();

        verify(statement).bindNull("sprite", String.class);
    }

    @Test
    void givenUnserializableCatalogValueWhenSavedThenReturnsClearFailure() throws Exception {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        ObjectMapper mapper = mock(ObjectMapper.class);
        JsonProcessingException failure = new JsonProcessingException("cannot encode") {};
        when(client.sql(anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(statement);
        when(mapper.writeValueAsString(org.mockito.ArgumentMatchers.any())).thenThrow(failure);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                new PostgresPokemonSpeciesRepository(client, mapper).save(species()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Could not serialize Pokemon species data");
    }

    private PokemonSpeciesSummary species() {
        return new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu", Collections.singletonList("electric"),
                new BaseStats(values()), "https://img.test/25.png");
    }

    private PokemonSpeciesSummary speciesWithoutSprite() {
        return new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu", Collections.singletonList("electric"),
                new BaseStats(values()), null);
    }

    private EnumMap<Stat, Integer> values() {
        EnumMap<Stat, Integer> result = new EnumMap<>(Stat.class);
        Arrays.stream(Stat.values()).forEach(stat -> result.put(stat, 1));
        return result;
    }
}
