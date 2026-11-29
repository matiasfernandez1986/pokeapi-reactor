package com.betwarrior.pokemon.app.config;

import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.service.CaptureDateProvider;
import com.betwarrior.pokemon.domain.service.PokemonIdGenerator;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.TrainerRepository;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase;
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryTrainerRepository;
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryPokemonSpeciesRepository;
import com.betwarrior.pokemon.infrastructure.persistence.postgres.PostgresTrainerRepository;
import com.betwarrior.pokemon.infrastructure.pokeapi.PersistingPokemonSpeciesPort;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import skaro.pokeapi.client.PokeApiClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class PokemonConfigurationTest {
    @Test
    void wiresBothTrainerAdaptersAndInjectsMemoryCatalogIntoCaptureUseCase() {
        PokemonConfiguration configuration = new PokemonConfiguration();
        TrainerRepository memory = configuration.memoryTrainerRepository();
        TrainerRepository postgres = configuration.postgresTrainerRepository(mock(DatabaseClient.class));
        assertThat(memory).isInstanceOf(InMemoryTrainerRepository.class);
        assertThat(postgres).isInstanceOf(PostgresTrainerRepository.class);

        PokemonSpeciesPort speciesPort = mock(PokemonSpeciesPort.class);
        com.betwarrior.pokemon.domain.service.StorageUnitOfWork storageUnitOfWork =
                mock(com.betwarrior.pokemon.domain.service.StorageUnitOfWork.class);
        PokemonIdGenerator idGenerator = mock(PokemonIdGenerator.class);
        CaptureDateProvider dateProvider = mock(CaptureDateProvider.class);
        CapturePokemonUseCase useCase = configuration.capturePokemonUseCase(
                speciesPort, storageUnitOfWork, idGenerator, dateProvider, memory);

        StepVerifier.create(useCase.capture(new CapturePokemonUseCase.CapturePokemonCommand(
                        25, 9, java.util.Collections.emptyMap(), java.util.Collections.emptyMap(),
                        null, null, false, "33333333-3333-4333-8333-333333333333", 4, 5, 1,
                        java.util.Collections.emptyList(), null)))
                .expectError(DomainException.class)
                .verify();
        verifyNoInteractions(speciesPort, storageUnitOfWork, idGenerator, dateProvider);
    }

    @Test
    void buildsPokeApiAdapterWithConfiguredWebClient() {
        PokemonConfiguration configuration = new PokemonConfiguration();
        com.betwarrior.pokemon.infrastructure.pokeapi.PokeApiSpeciesAdapter external =
                configuration.pokeApiSpeciesAdapter(mock(PokeApiClient.class), WebClient.builder().build());
        assertThat(configuration.pokemonSpeciesPort(external, new InMemoryPokemonSpeciesRepository(),
                new com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryItemCatalogRepository(),
                new com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryLocationAreaCatalogRepository()))
                .isInstanceOf(PersistingPokemonSpeciesPort.class);
    }
}
