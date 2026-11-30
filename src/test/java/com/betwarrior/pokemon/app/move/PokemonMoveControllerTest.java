package com.betwarrior.pokemon.app.move;

import com.betwarrior.pokemon.app.http.controller.move.PokemonMoveController;
import com.betwarrior.pokemon.app.http.error.ApiExceptionHandler;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.usecase.MovePokemonUseCase;
import com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryPokemonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.UUID;

import static com.betwarrior.pokemon.domain.model.storage.StorageLocation.ACTIVE_TEAM;
import static com.betwarrior.pokemon.domain.model.storage.StorageLocation.BOX;
import static com.betwarrior.pokemon.support.StorageTestFixtures.pokemon;

class PokemonMoveControllerTest {
    private final InMemoryPokemonRepository repository = new InMemoryPokemonRepository();
    private final WebTestClient client = WebTestClient.bindToController(
                    new PokemonMoveController(new MovePokemonUseCase(repository)))
            .controllerAdvice(new ApiExceptionHandler()).build();

    @Test
    void givenPokemonWhenMovedOverHttpThenReturnsUpdatedLocationAndPreservesId() {
        Pokemon pokemon = pokemon(BOX, 3);
        StepVerifier.create(repository.save(pokemon)).expectNextCount(1).verifyComplete();
        request(pokemon.id().value().toString(), "{\"location\":\"ACTIVE_TEAM\"}")
                .expectStatus().isOk().expectBody()
                .jsonPath("$.id").isEqualTo(pokemon.id().value().toString())
                .jsonPath("$.speciesId").isEqualTo(pokemon.species().id().value())
                .jsonPath("$.location").isEqualTo("ACTIVE_TEAM")
                .jsonPath("$.slot").isEqualTo(0);
        request(pokemon.id().value().toString(), "{\"location\":\"BOX\"}")
                .expectStatus().isOk().expectBody().jsonPath("$.location").isEqualTo("BOX");
    }

    @Test
    void givenUnknownIdWhenMovedOverHttpThenReturnsNotFound() {
        request(UUID.randomUUID().toString(), "{\"location\":\"BOX\"}").expectStatus().isNotFound();
    }

    @Test
    void givenMalformedIdWhenMovedOverHttpThenReturnsBadRequest() {
        request("invalid-id", "{\"location\":\"BOX\"}").expectStatus().isBadRequest();
    }

    @Test
    void givenMalformedOwnerIdWhenMovedOverHttpThenReturnsBadRequest() {
        client.patch().uri("/api/v1/trainers/{trainerId}/pokemons/{id}/location", "invalid", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"location\":\"BOX\"}")
                .exchange().expectStatus().isBadRequest();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"location\":null}", "{\"location\":\"UNKNOWN\"}", "null", "", "{"})
    void givenInvalidBodyWhenMovedOverHttpThenReturnsBadRequest(String body) {
        request(UUID.randomUUID().toString(), body).expectStatus().isBadRequest();
    }

    @Test
    void givenSameLocationWhenMovedOverHttpThenReturnsDomainError() {
        Pokemon pokemon = pokemon(BOX, 3);
        StepVerifier.create(repository.save(pokemon)).expectNextCount(1).verifyComplete();
        request(pokemon.id().value().toString(), "{\"location\":\"BOX\"}")
                .expectStatus().isBadRequest().expectBody().jsonPath("$.error")
                .isEqualTo("Pokemon is already in BOX");
    }

    @Test
    void givenFullTeamWhenMovedOverHttpThenReturnsDomainError() {
        Pokemon pokemon = pokemon(BOX, 3);
        StepVerifier.create(Flux.range(0, StorageLocation.ACTIVE_TEAM.capacity())
                .concatMap(slot -> repository.save(pokemon(ACTIVE_TEAM, slot)))
                .then(repository.save(pokemon))).expectNextCount(1).verifyComplete();
        request(pokemon.id().value().toString(), "{\"location\":\"ACTIVE_TEAM\"}")
                .expectStatus().isBadRequest().expectBody().jsonPath("$.error")
                .isEqualTo("Storage is full: ACTIVE_TEAM");
    }

    private WebTestClient.ResponseSpec request(String id, String body) {
        return client.patch().uri("/api/v1/trainers/{trainerId}/pokemons/{id}/location", "22222222-2222-4222-8222-222222222222", id)
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange();
    }
}
