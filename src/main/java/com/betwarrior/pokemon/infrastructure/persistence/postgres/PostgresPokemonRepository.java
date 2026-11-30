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
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.StorageSession;
import com.betwarrior.pokemon.domain.service.StorageUnitOfWork;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.r2dbc.spi.Row;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class PostgresPokemonRepository implements PokemonRepository, StorageUnitOfWork, StorageSession {
    private static final String INSERT_SQL = "INSERT INTO pokemon ("
            + "id, owner_trainer_id, species_id, base_stats, individual_values, effort_values, nature, ability_id, gender, shiny, "
            + "original_trainer_id, pokeball_id, captured_on, initial_level, origin_location_id, moves, equipped_item_id, location, slot"
            + ") VALUES ("
            + ":id, :ownerTrainerId, :speciesId, :baseStats, :individualValues, :effortValues, :nature, :abilityId, :gender, :shiny, "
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
                .bind("ownerTrainerId", p.ownerTrainerId().value())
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

    @Override
    public Mono<Pokemon> findById(PokemonId id) {
        return client.sql("SELECT * FROM pokemon WHERE id = :id")
                .bind("id", id.value())
                .map((row, metadata) -> fromRow(row))
                .one();
    }

    @Override
    public Mono<Pokemon> findById(PokemonId id, TrainerId owner) {
        return client.sql("SELECT * FROM pokemon WHERE id = :id AND owner_trainer_id = :owner")
                .bind("id", id.value()).bind("owner", owner.value())
                .map((row, metadata) -> fromRow(row)).one();
    }

    @Override
    public Flux<Pokemon> findByLocation(StorageLocation location) {
        return client.sql("SELECT * FROM pokemon WHERE location = :location ORDER BY slot")
                .bind("location", location.name())
                .map((row, metadata) -> fromRow(row))
                .all();
    }

    @Override
    public Flux<Pokemon> findByLocation(StorageLocation location, TrainerId owner) {
        return client.sql("SELECT * FROM pokemon WHERE location = :location AND owner_trainer_id = :owner ORDER BY slot")
                .bind("location", location.name()).bind("owner", owner.value())
                .map((row, metadata) -> fromRow(row)).all();
    }

    @Override
    public Flux<Pokemon> findAll() {
        return findByLocation(StorageLocation.ACTIVE_TEAM)
                .concatWith(findByLocation(StorageLocation.BOX));
    }

    @Override
    public Mono<Pokemon> insert(Pokemon pokemon) {
        return save(pokemon);
    }

    @Override
    public Mono<Pokemon> update(Pokemon pokemon) {
        return client.sql("UPDATE pokemon SET location = :location, slot = :slot WHERE id = :id")
                .bind("location", pokemon.location().name())
                .bind("slot", pokemon.slot())
                .bind("id", pokemon.id().value())
                .then().thenReturn(pokemon);
    }

    @Override
    public <T> Mono<T> execute(Function<StorageSession, Mono<T>> operation) {
        return Mono.defer(() -> {
            DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
            definition.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
            TransactionalOperator transaction = TransactionalOperator.create(
                    new R2dbcTransactionManager(client.getConnectionFactory()), definition);
            // Global storage currently has only 36 slots. Serialize writers across application instances.
            // READ COMMITTED takes a fresh snapshot for the reads after acquiring this lock.
            return transaction.execute(status -> client.sql("LOCK TABLE pokemon IN SHARE ROW EXCLUSIVE MODE")
                    .then().then(Mono.defer(() -> operation.apply(this)))).singleOrEmpty();
        });
    }

    private Pokemon fromRow(Row row) {
        try {
            Map<Stat, Integer> baseStats = objectMapper.readValue(row.get("base_stats", String.class), new TypeReference<EnumMap<Stat, Integer>>() {
            });
            Map<Stat, Integer> ivs = objectMapper.readValue(row.get("individual_values", String.class), new TypeReference<EnumMap<Stat, Integer>>() {
            });
            Map<Stat, Integer> evs = objectMapper.readValue(row.get("effort_values", String.class), new TypeReference<EnumMap<Stat, Integer>>() {
            });
            List<Integer> moveIds = objectMapper.readValue(row.get("moves", String.class), new TypeReference<List<Integer>>() {
            });
            Integer itemId = row.get("equipped_item_id", Integer.class);
            return new Pokemon(new PokemonId(row.get("id", java.util.UUID.class)),
                    new TrainerId(row.get("owner_trainer_id", java.util.UUID.class)),
                    new PokemonSpecies(new ExternalResourceId(row.get("species_id", Integer.class)), new BaseStats(baseStats)),
                    new IndividualValues(ivs), new EffortValues(evs), Nature.valueOf(row.get("nature", String.class)),
                    new Ability(new ExternalResourceId(row.get("ability_id", Integer.class))), Gender.valueOf(row.get("gender", String.class)),
                    new Shiny(row.get("shiny", Boolean.class)),
                    new CaptureMetadata(new TrainerId(row.get("original_trainer_id", java.util.UUID.class)),
                            new ExternalResourceId(row.get("pokeball_id", Integer.class)), row.get("captured_on", LocalDate.class),
                            row.get("initial_level", Integer.class), new ExternalResourceId(row.get("origin_location_id", Integer.class))),
                    new MoveSet(moveIds.stream().map(ExternalResourceId::new).collect(java.util.stream.Collectors.toList())),
                    itemId == null ? null : new EquippedItem(new ExternalResourceId(itemId)),
                    StorageLocation.valueOf(row.get("location", String.class)), row.get("slot", Integer.class));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Could not deserialize Pokemon data", exception);
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize Pokemon data", exception);
        }
    }
}
