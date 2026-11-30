package com.betwarrior.pokemon.app.config;

import com.betwarrior.pokemon.domain.service.*;
import com.betwarrior.pokemon.domain.usecase.*;
import com.betwarrior.pokemon.infrastructure.clock.SystemCaptureDateProvider;
import com.betwarrior.pokemon.infrastructure.identity.UuidPokemonIdGenerator;
import com.betwarrior.pokemon.infrastructure.persistence.memory.*;
import com.betwarrior.pokemon.infrastructure.persistence.postgres.*;
import com.betwarrior.pokemon.infrastructure.pokeapi.PersistingPokemonSpeciesPort;
import com.betwarrior.pokemon.infrastructure.pokeapi.PokeApiSpeciesAdapter;
import io.r2dbc.spi.ConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.r2dbc.connection.init.ConnectionFactoryInitializer;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.client.PokeApiClient;

@Configuration
@Import(skaro.pokeapi.PokeApiReactorCachingConfiguration.class)
public class PokemonConfiguration {
    @Bean
    CacheManager pokeApiCacheManager() {
        return new ConcurrentMapCacheManager();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    ConnectionFactoryInitializer pokemonSchemaInitializer(ConnectionFactory connectionFactory) {
        ConnectionFactoryInitializer initializer = new ConnectionFactoryInitializer();
        initializer.setConnectionFactory(connectionFactory);
        initializer.setDatabasePopulator(new ResourceDatabasePopulator(new ClassPathResource("schema.sql")));
        return initializer;
    }

    @Bean
    HttpClient pokeApiHttpClient() {
        return HttpClient.create();
    }

    @Bean
    PokeApiSpeciesAdapter pokeApiSpeciesAdapter(PokeApiClient client,
                                                @Qualifier(skaro.pokeapi.PokeApiReactorBaseConfiguration.POKEAPI_WEBCLIENT_BEAN) WebClient webClient) {
        return new PokeApiSpeciesAdapter(client, webClient);
    }

    @Bean
    @Primary
    PokemonSpeciesPort pokemonSpeciesPort(PokeApiSpeciesAdapter external, PokemonSpeciesRepository local,
                                          ItemCatalogRepository items, LocationAreaCatalogRepository locations) {
        return new PersistingPokemonSpeciesPort(external, local, items, locations);
    }

    @Bean
    PokemonIdGenerator pokemonIdGenerator() {
        return new UuidPokemonIdGenerator();
    }

    @Bean
    CaptureDateProvider captureDateProvider() {
        return new SystemCaptureDateProvider();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    PostgresPokemonRepository postgresPokemonRepository(DatabaseClient client) {
        return new PostgresPokemonRepository(client);
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    PokemonSpeciesRepository postgresPokemonSpeciesRepository(DatabaseClient client) {
        return new PostgresPokemonSpeciesRepository(client);
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    ItemCatalogRepository postgresItemCatalogRepository(DatabaseClient client) {
        return new PostgresItemCatalogRepository(client);
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    LocationAreaCatalogRepository postgresLocationAreaCatalogRepository(DatabaseClient client) {
        return new PostgresLocationAreaCatalogRepository(client);
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "memory", matchIfMissing = true)
    InMemoryPokemonRepository memoryPokemonRepository() {
        return new InMemoryPokemonRepository();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "memory", matchIfMissing = true)
    PokemonSpeciesRepository memoryPokemonSpeciesRepository() {
        return new InMemoryPokemonSpeciesRepository();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "memory", matchIfMissing = true)
    ItemCatalogRepository memoryItemCatalogRepository() {
        return new InMemoryItemCatalogRepository();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "memory", matchIfMissing = true)
    LocationAreaCatalogRepository memoryLocationAreaCatalogRepository() {
        return new InMemoryLocationAreaCatalogRepository();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "postgres")
    TrainerRepository postgresTrainerRepository(DatabaseClient client) {
        return new PostgresTrainerRepository(client);
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.mode", havingValue = "memory", matchIfMissing = true)
    TrainerRepository memoryTrainerRepository() {
        return new InMemoryTrainerRepository();
    }

    @Bean
    CapturePokemonUseCase capturePokemonUseCase(
            PokemonSpeciesPort speciesPort,
            StorageUnitOfWork storageUnitOfWork,
            PokemonIdGenerator idGenerator,
            CaptureDateProvider captureDateProvider,
            TrainerRepository trainerRepository) {
        return new CapturePokemonUseCase(speciesPort, storageUnitOfWork, idGenerator, captureDateProvider, trainerRepository);
    }

    @Bean
    GetTeamUseCase getTeamUseCase(PokemonRepository repository, PokemonSpeciesPort speciesPort) {
        return new GetTeamUseCase(repository, speciesPort);
    }

    @Bean
    GetBoxUseCase getBoxUseCase(PokemonRepository repository) {
        return new GetBoxUseCase(repository);
    }

    @Bean
    GetPokemonDetailUseCase getPokemonDetailUseCase(PokemonRepository repository, PokemonSpeciesPort speciesPort) {
        return new GetPokemonDetailUseCase(repository, speciesPort);
    }

    @Bean
    MovePokemonUseCase movePokemonUseCase(StorageUnitOfWork storageUnitOfWork) {
        return new MovePokemonUseCase(storageUnitOfWork);
    }
}
