package com.betwarrior.pokemon.app.query;

import com.betwarrior.pokemon.app.http.controller.query.GetPokemonDetailController;
import com.betwarrior.pokemon.app.http.error.ApiExceptionHandler;
import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonDetail;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.usecase.GetPokemonDetailUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetPokemonDetailControllerTest {
    @Test
    void givenPokemonDetailWhenRequestedOverHttpThenReturnsTechnicalAndSpeciesData() {
        GetPokemonDetailUseCase detail = mock(GetPokemonDetailUseCase.class);
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class), zeroes = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, 1);
            zeroes.put(stat, 0);
        }
        Pokemon pokemon = new Pokemon(new PokemonId(UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")),
                new PokemonSpecies(new ExternalResourceId(25), new BaseStats(stats)), new IndividualValues(zeroes), new EffortValues(zeroes),
                Nature.HARDY, new Ability(new ExternalResourceId(9)), Gender.GENDERLESS, new Shiny(false),
                new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")), new ExternalResourceId(4),
                        LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)), new MoveSet(Collections.emptyList()), null,
                StorageLocation.ACTIVE_TEAM, 0);
        PokemonSpeciesSummary species = new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu", Collections.singletonList("electric"),
                new BaseStats(stats), "sprite.png");
        when(detail.get(org.mockito.ArgumentMatchers.eq(pokemon.id()), any())).thenReturn(Mono.just(new PokemonDetail(pokemon, species)));
        WebTestClient client = WebTestClient.bindToController(new GetPokemonDetailController(detail)).build();

        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/{id}", "11111111-1111-4111-8111-111111111111", pokemon.id().value()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.id").isEqualTo(pokemon.id().value().toString()).jsonPath("$.speciesName").isEqualTo("pikachu")
                .jsonPath("$.initialLevel").isEqualTo(5)
                .jsonPath("$.originalTrainerId").isEqualTo("11111111-1111-4111-8111-111111111111");
    }

    @Test
    void givenUnknownPokemonIdWhenDetailRequestedThenReturnsNotFound() {
        GetPokemonDetailUseCase detail = mock(GetPokemonDetailUseCase.class);
        when(detail.get(any(PokemonId.class), any())).thenReturn(Mono.error(new PokemonNotFoundException("missing")));
        WebTestClient client = WebTestClient.bindToController(new GetPokemonDetailController(detail))
                .controllerAdvice(new ApiExceptionHandler()).build();

        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/{id}", "11111111-1111-4111-8111-111111111111", UUID.randomUUID()).exchange()
                .expectStatus().isNotFound().expectBody().jsonPath("$.error").isEqualTo("Pokemon not found: missing");
    }

    @Test
    void givenMalformedPokemonIdWhenDetailRequestedThenReturnsBadRequest() {
        GetPokemonDetailUseCase detail = mock(GetPokemonDetailUseCase.class);
        WebTestClient client = WebTestClient.bindToController(new GetPokemonDetailController(detail))
                .controllerAdvice(new ApiExceptionHandler()).build();

        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/{id}", "11111111-1111-4111-8111-111111111111", "not-a-uuid").exchange().expectStatus().isBadRequest();
    }
}
