package com.betwarrior.pokemon.app.capture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase.CapturePokemonCommand;
import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureController;
import com.betwarrior.pokemon.app.http.error.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class PokemonCaptureControllerTest {
    private CapturePokemonUseCase useCase;
    private WebTestClient client;

    @BeforeEach
    void setUp() {
        useCase = org.mockito.Mockito.mock(CapturePokemonUseCase.class);
        client = WebTestClient.bindToController(new PokemonCaptureController(useCase))
                .controllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void givenValidCaptureWhenPostedThenReturnsCreatedAndAssignedPokemon() {
        Pokemon pokemon = pokemon();
        when(useCase.capture(any())).thenReturn(Mono.just(pokemon));

        client.post().uri("/api/v1/pokemons")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validRequest())
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(pokemon.id().value().toString())
                .jsonPath("$.speciesId").isEqualTo(25)
                .jsonPath("$.location").isEqualTo("ACTIVE_TEAM")
                .jsonPath("$.slot").isEqualTo(0);
    }

    @Test
    void givenDomainFailureWhenPostedThenReturnsBadRequest() {
        when(useCase.capture(any())).thenReturn(Mono.error(new DomainException("Storage is full")));

        client.post().uri("/api/v1/pokemons")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validRequest())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Storage is full");
    }

    @Test
    void givenEquippedItemIdWhenPostedThenMapsItToExternalResourceId() {
        Pokemon pokemon = pokemon();
        when(useCase.capture(any())).thenReturn(Mono.just(pokemon));
        String request = validRequest().replace("\"moveIds\":[]", "\"moveIds\":[],\"equippedItemId\":132");

        client.post().uri("/api/v1/pokemons")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated();

        org.mockito.ArgumentCaptor<CapturePokemonCommand> command =
                org.mockito.ArgumentCaptor.forClass(CapturePokemonCommand.class);
        verify(useCase).capture(command.capture());
        org.assertj.core.api.Assertions.assertThat(command.getValue().equippedItem().id().value()).isEqualTo(132);
    }

    @Test
    void givenInvalidRequestWhenPostedThenReturnsBadRequest() {
        client.post().uri("/api/v1/pokemons")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    private String validRequest() {
        return "{\"speciesId\":25,\"abilityId\":9,"
                + "\"individualValues\":{\"HP\":1,\"ATTACK\":1,\"DEFENSE\":1,"
                + "\"SPECIAL_ATTACK\":1,\"SPECIAL_DEFENSE\":1,\"SPEED\":1},"
                + "\"effortValues\":{\"HP\":0,\"ATTACK\":0,\"DEFENSE\":0,"
                + "\"SPECIAL_ATTACK\":0,\"SPECIAL_DEFENSE\":0,\"SPEED\":0},"
                + "\"nature\":\"HARDY\",\"gender\":\"MALE\",\"shiny\":false,"
                + "\"originalTrainerId\":\"11111111-1111-4111-8111-111111111111\",\"pokeballId\":4,"
                + "\"initialLevel\":5,"
                + "\"originLocationId\":1,\"moveIds\":[]}";
    }

    private Pokemon pokemon() {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        Map<Stat, Integer> zeros = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, 1);
            zeros.put(stat, 0);
        }
        return new Pokemon(new PokemonId(UUID.randomUUID()),
                new PokemonSpecies(new ExternalResourceId(25), new BaseStats(stats)),
                new IndividualValues(stats), new EffortValues(zeros), Nature.HARDY,
                new Ability(new ExternalResourceId(9)), Gender.MALE, new Shiny(false),
                new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                        new ExternalResourceId(4), LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)),
                new MoveSet(java.util.Collections.emptyList()), null, StorageLocation.ACTIVE_TEAM, 0);
    }
}
