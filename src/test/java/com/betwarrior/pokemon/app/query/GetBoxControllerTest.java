package com.betwarrior.pokemon.app.query;

import com.betwarrior.pokemon.app.http.controller.query.GetBoxController;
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
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.usecase.GetBoxUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetBoxControllerTest {
    @Test
    void givenMalformedOwnerIdWhenRequestedOverHttpThenReturnsBadRequest() {
        GetBoxUseCase box = mock(GetBoxUseCase.class);
        WebTestClient client = WebTestClient.bindToController(new GetBoxController(box)).build();
        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/box", "invalid").exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void givenEmptyBoxWhenRequestedOverHttpThenReturnsEmptyArray() {
        GetBoxUseCase box = mock(GetBoxUseCase.class);
        when(box.get(any())).thenReturn(Flux.empty());
        WebTestClient client = WebTestClient.bindToController(new GetBoxController(box)).build();
        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/box", "11111111-1111-4111-8111-111111111111").exchange().expectStatus().isOk().expectBody().json("[]");
    }

    @Test
    void givenPokemonInBoxWhenRequestedOverHttpThenReturnsItsListFields() {
        GetBoxUseCase box = mock(GetBoxUseCase.class);
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class), zeroes = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, 1);
            zeroes.put(stat, 0);
        }
        Pokemon pokemon = new Pokemon(new PokemonId(UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")),
                new PokemonSpecies(new ExternalResourceId(133), new BaseStats(stats)), new IndividualValues(zeroes), new EffortValues(zeroes),
                Nature.HARDY, new Ability(new ExternalResourceId(1)), Gender.GENDERLESS, new Shiny(false),
                new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")), new ExternalResourceId(4),
                        LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)), new MoveSet(Collections.emptyList()), null,
                StorageLocation.BOX, 3);
        when(box.get(any())).thenReturn(Flux.just(pokemon));
        WebTestClient client = WebTestClient.bindToController(new GetBoxController(box)).build();

        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/box", "11111111-1111-4111-8111-111111111111").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$[0].id").isEqualTo("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")
                .jsonPath("$[0].speciesId").isEqualTo(133).jsonPath("$[0].location").isEqualTo("BOX")
                .jsonPath("$[0].slot").isEqualTo(3);
    }
}
