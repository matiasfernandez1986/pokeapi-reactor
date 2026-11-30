package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class PostgresPokemonRepositoryIntegrationTest extends com.betwarrior.pokemon.support.PokemonStorageContract {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("pokemon")
            .withUsername("pokemon")
            .withPassword("pokemon");
    private DatabaseClient client;
    private PostgresPokemonRepository repository;
    private PostgresTrainerRepository trainerRepository;
    private PostgresPokemonSpeciesRepository speciesRepository;
    private PostgresItemCatalogRepository itemRepository;
    private PostgresLocationAreaCatalogRepository locationRepository;

    @Override
    protected com.betwarrior.pokemon.domain.service.PokemonRepository storageRepository() {
        return repository;
    }

    protected com.betwarrior.pokemon.domain.service.StorageUnitOfWork storageUnitOfWork() {
        return repository;
    }

    @BeforeEach
    void setUp() {
        PostgresqlConnectionFactory connectionFactory = new PostgresqlConnectionFactory(
                PostgresqlConnectionConfiguration.builder()
                        .host(POSTGRES.getHost())
                        .port(POSTGRES.getFirstMappedPort())
                        .database(POSTGRES.getDatabaseName())
                        .username(POSTGRES.getUsername())
                        .password(POSTGRES.getPassword())
                        .build());
        client = DatabaseClient.create(connectionFactory);
        repository = new PostgresPokemonRepository(client);
        trainerRepository = new PostgresTrainerRepository(client);
        speciesRepository = new PostgresPokemonSpeciesRepository(client);
        itemRepository = new PostgresItemCatalogRepository(client);
        locationRepository = new PostgresLocationAreaCatalogRepository(client);

        StepVerifier.create(Mono.from(connectionFactory.create())
                        .flatMap(connection -> new ResourceDatabasePopulator(new ClassPathResource("schema.sql"))
                                .populate(connection)
                                .then(Mono.from(connection.close()))))
                .verifyComplete();
        StepVerifier.create(client.sql("TRUNCATE TABLE pokemon").then())
                .verifyComplete();
        StepVerifier.create(client.sql("TRUNCATE TABLE pokemon_species").then()).verifyComplete();
        StepVerifier.create(client.sql("TRUNCATE TABLE capture_item, capture_location_area").then()).verifyComplete();
    }

    @Test
    void givenCaptureCatalogEntriesWhenSavedThenCanBeReadAndUpdated() {
        ItemCatalogEntry ball = new ItemCatalogEntry(new ExternalResourceId(4), "poke-ball", "standard-balls");
        ItemCatalogEntry updatedBall = new ItemCatalogEntry(new ExternalResourceId(4), "great-ball", "standard-balls");
        LocationAreaCatalogEntry area = new LocationAreaCatalogEntry(new ExternalResourceId(1), "forest");
        StepVerifier.create(itemRepository.save(ball).then(itemRepository.save(updatedBall)).then(itemRepository.findById(4))
                        .zipWith(locationRepository.save(area).then(locationRepository.findById(1))))
                .assertNext(values -> {
                    assertThat(values.getT1().name()).isEqualTo("great-ball");
                    assertThat(values.getT1().category()).isEqualTo("standard-balls");
                    assertThat(values.getT2().name()).isEqualTo("forest");
                }).verifyComplete();
        StepVerifier.create(itemRepository.findById(999)).verifyComplete();
        StepVerifier.create(locationRepository.findById(999)).verifyComplete();
    }

    @Test
    void givenSpeciesWhenSavedThenCanBeReadAndUpdatedByExternalId() {
        PokemonSpeciesSummary pikachu = speciesSummary("pikachu");
        PokemonSpeciesSummary raichu = speciesSummary("raichu");
        StepVerifier.create(speciesRepository.save(pikachu)
                        .then(speciesRepository.findById(25))
                        .flatMap(first -> speciesRepository.save(raichu).then(speciesRepository.findById(25))))
                .assertNext(actual -> {
                    assertThat(actual.name()).isEqualTo("raichu");
                    assertThat(actual.types()).containsExactly("electric");
                    assertThat(actual.baseStats().get(Stat.SPEED)).isEqualTo(90);
                    assertThat(actual.frontDefaultSprite()).isEqualTo("https://img.test/25.png");
                    assertThat(actual.abilityIds()).containsExactly(9);
                    assertThat(actual.moveIds()).containsExactly(84);
                }).verifyComplete();
    }

    private PokemonSpeciesSummary speciesSummary(String name) {
        return new PokemonSpeciesSummary(new ExternalResourceId(25), name,
                Collections.singletonList("electric"), new BaseStats(values(90)), "https://img.test/25.png",
                Collections.singletonList(9), Collections.singletonList(84));
    }

    @Test
    void givenSchemaAndPostgresWhenSavingPokemonThenPersistsCompleteAggregate() {
        Pokemon pokemon = pokemon();

        StepVerifier.create(repository.save(pokemon)
                        .then(client.sql("SELECT * FROM pokemon WHERE id = :id")
                                .bind("id", pokemon.id().value())
                                .map((row, metadata) -> row)
                                .one()))
                .assertNext(row -> {
                    assertThat(row.get("species_id", Integer.class)).isEqualTo(54);
                    assertThat(row.get("base_stats", String.class)).contains("\"HP\":45");
                    assertThat(row.get("individual_values", String.class)).contains("\"ATTACK\":10");
                    assertThat(row.get("effort_values", String.class)).contains("\"SPEED\":2");
                    assertThat(row.get("nature", String.class)).isEqualTo("HARDY");
                    assertThat(row.get("ability_id", Integer.class)).isEqualTo(6);
                    assertThat(row.get("gender", String.class)).isEqualTo("FEMALE");
                    assertThat(row.get("shiny", Boolean.class)).isTrue();
                    assertThat(row.get("original_trainer_id", UUID.class)).isEqualTo(UUID.fromString("22222222-2222-4222-8222-222222222222"));
                    assertThat(row.get("pokeball_id", Integer.class)).isEqualTo(3);
                    assertThat(row.get("captured_on", LocalDate.class)).isEqualTo(LocalDate.parse("2026-11-28"));
                    assertThat(row.get("initial_level", Integer.class)).isEqualTo(14);
                    assertThat(row.get("origin_location_id", Integer.class)).isEqualTo(1);
                    assertThat(row.get("moves", String.class)).isEqualTo("[55]");
                    assertThat(row.get("equipped_item_id", Integer.class)).isEqualTo(132);
                    assertThat(row.get("location", String.class)).isEqualTo("BOX");
                    assertThat(row.get("slot", Integer.class)).isEqualTo(4);
                })
                .verifyComplete();

        StepVerifier.create(repository.countByLocation(StorageLocation.BOX))
                .expectNext(1L)
                .verifyComplete();
    }

    @Test
    void givenPokemonInPostgresWhenQueriedByLocationThenRehydratesCompleteAggregate() {
        Pokemon expected = pokemon();
        StepVerifier.create(repository.save(expected).thenMany(repository.findByLocation(StorageLocation.BOX)))
                .assertNext(actual -> {
                    assertThat(actual.id()).isEqualTo(expected.id());
                    assertThat(actual.species().id()).isEqualTo(expected.species().id());
                    assertThat(actual.individualValues().asMap()).isEqualTo(expected.individualValues().asMap());
                    assertThat(actual.effortValues().asMap()).isEqualTo(expected.effortValues().asMap());
                    assertThat(actual.captureMetadata().originalTrainerId()).isEqualTo(expected.captureMetadata().originalTrainerId());
                    assertThat(actual.moves().moves()).isEqualTo(expected.moves().moves());
                    assertThat(actual.equippedItem().id()).isEqualTo(expected.equippedItem().id());
                    assertThat(actual.location()).isEqualTo(StorageLocation.BOX);
                    assertThat(actual.slot()).isEqualTo(expected.slot());
                })
                .verifyComplete();
    }

    @Test
    void givenPokemonsAcrossLocationsAndSlotsWhenQueriedThenFiltersAndOrdersBySlot() {
        Pokemon boxLater = pokemonAt(UUID.randomUUID(), StorageLocation.BOX, 4);
        Pokemon team = pokemonAt(UUID.randomUUID(), StorageLocation.ACTIVE_TEAM, 0);
        Pokemon boxFirst = pokemonAt(UUID.randomUUID(), StorageLocation.BOX, 1);

        StepVerifier.create(repository.save(boxLater).then(repository.save(team)).then(repository.save(boxFirst))
                        .thenMany(repository.findByLocation(StorageLocation.BOX).map(Pokemon::slot).collectList()))
                .assertNext(slots -> assertThat(slots).containsExactly(1, 4))
                .verifyComplete();
    }

    @Test
    void givenSeededTrainerWhenLookedUpThenReturnsTrainerAndUnknownIdIsEmpty() {
        TrainerId ashId = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));
        StepVerifier.create(trainerRepository.findById(ashId))
                .assertNext(trainer -> {
                    assertThat(trainer.id()).isEqualTo(ashId);
                    assertThat(trainer.name()).isEqualTo("Ash");
                })
                .verifyComplete();

        StepVerifier.create(trainerRepository.findById(new TrainerId(UUID.randomUUID())))
                .verifyComplete();
    }

    @Test
    void givenUnknownOriginalTrainerWhenSavingPokemonThenForeignKeyRejectsAggregate() {
        StepVerifier.create(repository.save(pokemonWithTrainer(UUID.randomUUID())))
                .expectError()
                .verify();
    }

    @Test
    void givenOccupiedStorageSlotWhenSavingAnotherPokemonThenDatabaseRejectsDuplicate() {
        Pokemon pokemon = pokemon();

        StepVerifier.create(repository.save(pokemon)
                        .then(repository.save(pokemonWithId(UUID.randomUUID()))))
                .expectError()
                .verify();
    }

    @Test
    void givenTwoOwnersUsingSameLocationSlotWhenQueriedThenPostgresKeepsCollectionsSeparate() {
        TrainerId ash = new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111"));
        Pokemon mistyPokemon = pokemonAt(UUID.randomUUID(), StorageLocation.ACTIVE_TEAM, 0);
        Pokemon ashPokemon = withOwner(pokemonAt(UUID.randomUUID(), StorageLocation.ACTIVE_TEAM, 0), ash);

        StepVerifier.create(repository.save(mistyPokemon).then(repository.save(ashPokemon))
                        .thenMany(repository.findByLocation(StorageLocation.ACTIVE_TEAM, ash)))
                .assertNext(found -> {
                    assertThat(found.id()).isEqualTo(ashPokemon.id());
                    assertThat(found.ownerTrainerId()).isEqualTo(ash);
                }).verifyComplete();
        StepVerifier.create(repository.findByLocation(StorageLocation.ACTIVE_TEAM,
                        new TrainerId(UUID.fromString("22222222-2222-4222-8222-222222222222"))))
                .assertNext(found -> {
                    assertThat(found.id()).isEqualTo(mistyPokemon.id());
                    assertThat(found.ownerTrainerId()).isEqualTo(mistyPokemon.ownerTrainerId());
                }).verifyComplete();
    }

    @Test
    void givenInsertFailureWhenCapturedThenRollsBackAndReleasesStorageLock() {
        Pokemon invalid = pokemonWithTrainer(UUID.randomUUID());
        StepVerifier.create(repository.execute(session -> session.insert(invalid))).expectError().verify();
        StepVerifier.create(repository.findById(invalid.id())).verifyComplete();
        StepVerifier.create(repository.execute(session -> session.findAll().collectList()
                        .map(occupants -> new com.betwarrior.pokemon.domain.service.PokemonStorageService()
                                .assignCapture(pokemon(), occupants))
                        .flatMap(session::insert)))
                .assertNext(saved -> {
                    assertThat(saved.location()).isEqualTo(StorageLocation.ACTIVE_TEAM);
                    assertThat(saved.slot()).isZero();
                }).verifyComplete();
    }

    private Pokemon pokemon() {
        return pokemonWithId(UUID.randomUUID());
    }

    private Pokemon pokemonWithId(UUID id) {
        return pokemonWithId(id, UUID.fromString("22222222-2222-4222-8222-222222222222"));
    }

    private Pokemon pokemonWithTrainer(UUID trainerId) {
        return pokemonWithId(UUID.randomUUID(), trainerId);
    }

    private Pokemon pokemonWithId(UUID id, UUID trainerId) {
        return pokemonAt(id, trainerId, StorageLocation.BOX, 4);
    }

    private Pokemon pokemonAt(UUID id, StorageLocation location, int slot) {
        return pokemonAt(id, UUID.fromString("22222222-2222-4222-8222-222222222222"), location, slot);
    }

    private Pokemon pokemonAt(UUID id, UUID trainerId, StorageLocation location, int slot) {
        Map<Stat, Integer> baseStats = values(45);
        Map<Stat, Integer> ivs = values(10);
        Map<Stat, Integer> evs = values(0);
        evs.put(Stat.SPEED, 2);
        return new Pokemon(
                new PokemonId(id),
                new PokemonSpecies(new ExternalResourceId(54), new BaseStats(baseStats)),
                new IndividualValues(ivs),
                new EffortValues(evs),
                Nature.HARDY,
                new Ability(new ExternalResourceId(6)),
                Gender.FEMALE,
                new Shiny(true),
                new CaptureMetadata(new TrainerId(trainerId),
                        new ExternalResourceId(3), LocalDate.parse("2026-11-28"), 14, new ExternalResourceId(1)),
                new MoveSet(Collections.singletonList(new ExternalResourceId(55))),
                new EquippedItem(new ExternalResourceId(132)),
                location,
                slot);
    }

    private Pokemon withOwner(Pokemon pokemon, TrainerId owner) {
        return new Pokemon(pokemon.id(), owner, pokemon.species(), pokemon.individualValues(), pokemon.effortValues(),
                pokemon.nature(), pokemon.ability(), pokemon.gender(), pokemon.shiny(), pokemon.captureMetadata(),
                pokemon.moves(), pokemon.equippedItem(), pokemon.location(), pokemon.slot());
    }

    private Map<Stat, Integer> values(int value) {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            values.put(stat, value);
        }
        return values;
    }
}
