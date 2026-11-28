package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
import java.util.List;
import java.util.Map;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public final class PostgresPokemonSpeciesRepository implements PokemonSpeciesRepository {
    private final DatabaseClient client;
    private final ObjectMapper mapper;

    public PostgresPokemonSpeciesRepository(DatabaseClient client) {
        this(client, new ObjectMapper());
    }

    PostgresPokemonSpeciesRepository(DatabaseClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public Mono<PokemonSpeciesSummary> findById(int id) {
        return client.sql("SELECT id, name, types, base_stats, front_default_sprite FROM pokemon_species WHERE id = :id")
                .bind("id", id)
                .map((row, metadata) -> new PokemonSpeciesSummary(
                        new ExternalResourceId(row.get("id", Integer.class)),
                        row.get("name", String.class),
                        read(row.get("types", String.class), new TypeReference<List<String>>() {}),
                        new BaseStats(read(row.get("base_stats", String.class), new TypeReference<Map<Stat, Integer>>() {})),
                        row.get("front_default_sprite", String.class)))
                .one();
    }

    @Override
    public Mono<PokemonSpeciesSummary> save(PokemonSpeciesSummary species) {
        DatabaseClient.GenericExecuteSpec statement = client.sql("INSERT INTO pokemon_species (id, name, types, base_stats, front_default_sprite) "
                        + "VALUES (:id, :name, :types, :baseStats, :sprite) ON CONFLICT (id) DO UPDATE SET "
                        + "name = EXCLUDED.name, types = EXCLUDED.types, base_stats = EXCLUDED.base_stats, "
                        + "front_default_sprite = EXCLUDED.front_default_sprite")
                .bind("id", species.id().value())
                .bind("name", species.name())
                .bind("types", json(species.types()))
                .bind("baseStats", json(species.baseStats().asMap()));
        statement = species.frontDefaultSprite() == null
                ? statement.bindNull("sprite", String.class)
                : statement.bind("sprite", species.frontDefaultSprite());
        return statement.then().thenReturn(species);
    }

    private String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize Pokemon species data", exception);
        }
    }

    private <T> T read(String value, TypeReference<T> type) {
        try {
            return mapper.readValue(value, type);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Could not deserialize Pokemon species data", exception);
        }
    }
}
