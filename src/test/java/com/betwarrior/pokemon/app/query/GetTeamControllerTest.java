package com.betwarrior.pokemon.app.query;

import com.betwarrior.pokemon.app.http.controller.query.GetTeamController;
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
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.summary.PokemonSummary;
import com.betwarrior.pokemon.domain.usecase.GetTeamUseCase;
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

class GetTeamControllerTest {
    @Test
    void givenMalformedOwnerIdWhenRequestedOverHttpThenReturnsBadRequest() {
        GetTeamUseCase team = mock(GetTeamUseCase.class);
        WebTestClient client = WebTestClient.bindToController(new GetTeamController(team)).build();
        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/team", "invalid").exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void givenTeamSummaryWhenRequestedOverHttpThenReturnsSpeciesPresentationData() {
        GetTeamUseCase team = mock(GetTeamUseCase.class);
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class), zeroes = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            stats.put(stat, 1);
            zeroes.put(stat, 0);
        }
        Pokemon pokemon = new Pokemon(new PokemonId(UUID.randomUUID()), new PokemonSpecies(new ExternalResourceId(25), new BaseStats(stats)),
                new IndividualValues(zeroes), new EffortValues(zeroes), Nature.HARDY, new Ability(new ExternalResourceId(9)),
                Gender.GENDERLESS, new Shiny(false), new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                new ExternalResourceId(4), LocalDate.parse("2026-11-28"), 5, new ExternalResourceId(1)), new MoveSet(Collections.emptyList()), null,
                StorageLocation.ACTIVE_TEAM, 0);
        PokemonSpeciesSummary species = new PokemonSpeciesSummary(new ExternalResourceId(25), "pikachu", Collections.singletonList("electric"), new BaseStats(stats), "sprite.png");
        when(team.get(any())).thenReturn(Flux.just(new PokemonSummary(pokemon, species)));
        WebTestClient client = WebTestClient.bindToController(new GetTeamController(team)).build();

        client.get().uri("/api/v1/trainers/{trainerId}/pokemons/team", "11111111-1111-4111-8111-111111111111").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[0].speciesName").isEqualTo("pikachu").jsonPath("$[0].types").isArray()
                .jsonPath("$[0].individualValues.HP").isEqualTo(0)
                .jsonPath("$[0].effortValues.HP").isEqualTo(0)
                .jsonPath("$[0].nature").isEqualTo("HARDY")
                .jsonPath("$[0].abilityId").isEqualTo(9)
                .jsonPath("$[0].gender").isEqualTo("GENDERLESS")
                .jsonPath("$[0].shiny").isEqualTo(false)
                .jsonPath("$[0].originalTrainerId").isEqualTo("11111111-1111-4111-8111-111111111111")
                .jsonPath("$[0].pokeballId").isEqualTo(4)
                .jsonPath("$[0].capturedOn[0]").isEqualTo(2026)
                .jsonPath("$[0].capturedOn[1]").isEqualTo(11)
                .jsonPath("$[0].capturedOn[2]").isEqualTo(28)
                .jsonPath("$[0].initialLevel").isEqualTo(5)
                .jsonPath("$[0].originLocationId").isEqualTo(1)
                .jsonPath("$[0].moves").isArray()
                .jsonPath("$[0].equippedItemId").doesNotExist();
    }
}
