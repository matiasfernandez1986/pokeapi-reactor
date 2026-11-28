package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public final class PostgresPokemonRepository implements PokemonRepository {
    private static final String INSERT_SQL = "INSERT INTO pokemon ("
            + "id, species_id, base_stats, individual_values, effort_values, nature, ability_id, gender, shiny, "
            + "original_trainer_id, pokeball_id, captured_on, initial_level, origin_location_id, moves, equipped_item_id, location, slot"
            + ") VALUES ("
                + ":id, :speciesId, :baseStats, :individualValues, :effortValues, :nature, :abilityId, :gender, :shiny, "
                + ":originalTrainerId, :pokeballId, :capturedOn, :initialLevel, :originLocationId, :moves, :equippedItemId, :location, :slot"
            + ")";

    private final DatabaseClient client;
    private final ObjectMapper objectMapper;

    public PostgresPokemonRepository(DatabaseClient client) {
        this(client, new ObjectMapper());
    }

    PostgresPokemonRepository(DatabaseClient client, ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }

    public Mono<Long> countByLocation(StorageLocation location) {
        return client.sql("SELECT COUNT(*) AS total FROM pokemon WHERE location = :location")
                .bind("location", location.name())
                .map(row -> row.get("total", Long.class))
                .one();
    }

    public Mono<Pokemon> save(Pokemon p) {
        DatabaseClient.GenericExecuteSpec statement = client.sql(INSERT_SQL)
                .bind("id", p.id().value())
                .bind("speciesId", p.species().id().value())
                .bind("baseStats", json(p.species().baseStats().asMap()))
                .bind("individualValues", json(p.individualValues().asMap()))
                .bind("effortValues", json(p.effortValues().asMap()))
                .bind("nature", p.nature().name())
                .bind("abilityId", p.ability().id().value())
                .bind("gender", p.gender().name())
                .bind("shiny", p.shiny().isShiny())
                .bind("originalTrainerId", p.captureMetadata().originalTrainerId().value())
                .bind("pokeballId", p.captureMetadata().pokeballId().value())
                .bind("capturedOn", p.captureMetadata().capturedOn())
                .bind("initialLevel", p.captureMetadata().initialLevel())
                .bind("originLocationId", p.captureMetadata().originLocationId().value())
                .bind("moves", json(p.moves().moves().stream()
                        .map(com.betwarrior.pokemon.domain.model.ExternalResourceId::value)
                        .collect(java.util.stream.Collectors.toList())))
                .bind("location", p.location().name())
                .bind("slot", p.slot());

        if (p.equippedItem() == null) {
            statement = statement.bindNull("equippedItemId", Integer.class);
        } else {
            statement = statement.bind("equippedItemId", p.equippedItem().id().value());
        }

        return statement.then().thenReturn(p);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize Pokemon data", exception);
        }
    }
}
