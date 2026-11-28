package com.betwarrior.pokemon.infrastructure.pokeapi;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.pokemon.PokemonAbility;
import skaro.pokeapi.resource.pokemon.PokemonMove;
import skaro.pokeapi.resource.pokemon.PokemonStat;
import skaro.pokeapi.resource.pokemon.PokemonType;
import skaro.pokeapi.resource.pokemon.PokemonSprites;
import skaro.pokeapi.resource.NamedApiResource;
import skaro.pokeapi.resource.locationarea.LocationArea;
import skaro.pokeapi.resource.move.Move;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

class PokeApiSpeciesAdapterTest {

    @Test
    void givenSpeciesNotFoundWhenLookedUpThenReturnsEmpty() {
        PokeApiClient client = mock(PokeApiClient.class);
        when(client.getResource(Pokemon.class, "999999"))
                .thenReturn(Mono.error(WebClientResponseException.create(404, "Not Found", null, null, null)));

        StepVerifier.create(new PokeApiSpeciesAdapter(client).findById(999999))
                .verifyComplete();
    }

    @Test
    void givenExternalServerFailureWhenLookedUpThenPropagatesFailure() {
        PokeApiClient client = mock(PokeApiClient.class);
        WebClientResponseException failure = WebClientResponseException.create(503, "Unavailable", null, null, null);
        when(client.getResource(Pokemon.class, "25")).thenReturn(Mono.error(failure));

        StepVerifier.create(new PokeApiSpeciesAdapter(client).findById(25))
                .expectErrorMatches(error -> error == failure)
                .verify();
    }

    @Test
    void givenExistingPokemonWhenLookedUpThenMapsNumericIdAndAllBaseStats() {
        PokeApiClient client = mock(PokeApiClient.class);
        Pokemon pokemon = new Pokemon();
        pokemon.setId(25);
        pokemon.setName("pikachu");
        pokemon.setStats(Arrays.asList(stat("hp", 35), stat("attack", 55), stat("defense", 40),
                stat("special-attack", 50), stat("special-defense", 50), stat("speed", 90)));
        when(client.getResource(Pokemon.class, "25")).thenReturn(Mono.just(pokemon));

        StepVerifier.create(new PokeApiSpeciesAdapter(client).findById(25))
                .assertNext(species -> {
                    assertThat(species.id().value()).isEqualTo(25);
                    assertThat(species.baseStats().asMap()).hasSize(6);
                    assertThat(species.baseStats().get(com.betwarrior.pokemon.domain.model.stats.Stat.SPEED)).isEqualTo(90);
                })
                .verifyComplete();
    }

    @Test
    void givenExistingPokemonWhenSummaryRequestedThenMapsNameTypesStatsAndSprite() {
        PokeApiClient client = mock(PokeApiClient.class);
        Pokemon pokemon = new Pokemon();
        pokemon.setId(25); pokemon.setName("pikachu");
        pokemon.setStats(Arrays.asList(stat("hp", 35), stat("attack", 55), stat("defense", 40),
                stat("special-attack", 50), stat("special-defense", 50), stat("speed", 90)));
        NamedApiResource<skaro.pokeapi.resource.type.Type> electric = new NamedApiResource<>(); electric.setName("electric");
        PokemonType type = new PokemonType(); type.setSlot(1); type.setType(electric);
        pokemon.setTypes(Collections.singletonList(type));
        PokemonSprites sprites = new PokemonSprites(); sprites.setFrontDefault("https://img.test/pikachu.png"); pokemon.setSprites(sprites);
        PokemonAbility ability = new PokemonAbility();
        NamedApiResource<skaro.pokeapi.resource.ability.Ability> staticAbility = new NamedApiResource<>();
        staticAbility.setUrl("https://pokeapi.co/api/v2/ability/9/"); ability.setAbility(staticAbility);
        pokemon.setAbilities(Collections.singletonList(ability));
        PokemonMove move = new PokemonMove();
        NamedApiResource<Move> moveResource = new NamedApiResource<>(); moveResource.setUrl("https://pokeapi.co/api/v2/move/84/"); move.setMove(moveResource);
        pokemon.setMoves(Collections.singletonList(move));
        when(client.getResource(Pokemon.class, "25")).thenReturn(Mono.just(pokemon));

        StepVerifier.create(new PokeApiSpeciesAdapter(client).findSummaryById(25))
                .assertNext(summary -> {
                    assertThat(summary.name()).isEqualTo("pikachu");
                    assertThat(summary.types()).containsExactly("electric");
                    assertThat(summary.baseStats().get(com.betwarrior.pokemon.domain.model.stats.Stat.SPEED)).isEqualTo(90);
                    assertThat(summary.frontDefaultSprite()).isEqualTo("https://img.test/pikachu.png");
                    assertThat(summary.abilityIds()).containsExactly(9);
                    assertThat(summary.moveIds()).containsExactly(84);
                }).verifyComplete();
    }

    @Test
    void givenExternalItemAndAreaWhenLookedUpThenMapsOnlyCaptureMetadata() {
        PokeApiClient client = mock(PokeApiClient.class);
        LocationArea area = new LocationArea(); area.setName("forest-area");
        when(client.getResource(LocationArea.class, "1")).thenReturn(Mono.just(area));
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body("{\"id\":4,\"name\":\"poke-ball\",\"category\":{\"name\":\"standard-balls\"}}")
                .build());
        PokeApiSpeciesAdapter adapter = new PokeApiSpeciesAdapter(client,
                WebClient.builder().baseUrl("https://pokeapi.test/api/v2/").exchangeFunction(exchange).build());

        StepVerifier.create(adapter.findItemById(4))
                .assertNext(item -> {
                    assertThat(item.id().value()).isEqualTo(4);
                    assertThat(item.name()).isEqualTo("poke-ball");
                    assertThat(item.category()).isEqualTo("standard-balls");
                    assertThat(item.isPokeBall()).isTrue();
                }).verifyComplete();
        StepVerifier.create(adapter.findLocationAreaById(1))
                .assertNext(value -> {
                    assertThat(value.id().value()).isEqualTo(1);
                    assertThat(value.name()).isEqualTo("forest-area");
                }).verifyComplete();
    }

    @Test
    void givenValidExternalIdsWhenValidatedThenAcceptsPokeballHeldItemAndLocation() {
        PokeApiClient client = pokemonWithCatalogResources();
        WebClient itemClient = itemClient(HttpStatus.OK);

        StepVerifier.create(new PokeApiSpeciesAdapter(client, itemClient)
                        .validateResources(25, 9, Collections.singletonList(84), 132, 4, 1))
                .verifyComplete();
    }

    @Test
    void givenAbilityOrMoveOutsideSpeciesWhenValidatedThenRejectsRequest() {
        PokeApiClient client = pokemonWithCatalogResources();
        PokeApiSpeciesAdapter adapter = new PokeApiSpeciesAdapter(client, itemClient(HttpStatus.OK));

        StepVerifier.create(adapter.validateResources(25, 31, Collections.singletonList(84), null, 4, 1))
                .expectErrorMatches(error -> error.getMessage().contains("Ability id is not valid"))
                .verify();
        StepVerifier.create(adapter.validateResources(25, 9, Collections.singletonList(85), null, 4, 1))
                .expectErrorMatches(error -> error.getMessage().contains("move ids are not valid"))
                .verify();
    }

    @Test
    void givenExistingItemWhichIsNotBallWhenValidatedThenRejectsIt() {
        PokeApiClient client = pokemonWithCatalogResources();
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body("{\"id\":4,\"name\":\"oran-berry\",\"category\":{\"name\":\"berries\"}}")
                .build());
        WebClient items = WebClient.builder().baseUrl("https://pokeapi.test/api/v2/").exchangeFunction(exchange).build();

        StepVerifier.create(new PokeApiSpeciesAdapter(client, items)
                        .validateResources(25, 9, Collections.emptyList(), null, 4, 1))
                .expectErrorMatches(error -> error.getMessage().contains("not a Poké Ball"))
                .verify();
    }

    @Test
    void givenItemWithoutCategoryWhenValidatedAsBallThenRejectsIt() {
        PokeApiClient client = pokemonWithCatalogResources();
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body("{\"id\":4,\"name\":\"mystery-item\"}")
                .build());
        WebClient items = WebClient.builder().baseUrl("https://pokeapi.test/api/v2/").exchangeFunction(exchange).build();

        StepVerifier.create(new PokeApiSpeciesAdapter(client, items)
                        .validateResources(25, 9, Collections.emptyList(), null, 4, 1))
                .expectErrorMatches(error -> error.getMessage().contains("not a Poké Ball"))
                .verify();
    }

    @Test
    void givenMissingPokeballWhenValidatedThenReturnsDomainError() {
        PokeApiClient client = pokemonWithCatalogResources();
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.NOT_FOUND).build());
        WebClient items = WebClient.builder().baseUrl("https://pokeapi.test/api/v2/").exchangeFunction(exchange).build();

        StepVerifier.create(new PokeApiSpeciesAdapter(client, items)
                        .validateResources(25, 9, Collections.emptyList(), null, 4, 1))
                .expectErrorMatches(error -> error.getMessage().contains("Unknown Poké Ball id: 4"))
                .verify();
    }

    @Test
    void givenMissingItemWebClientWhenValidatedThenFailsAsConfigurationError() {
        PokeApiClient client = pokemonWithCatalogResources();
        StepVerifier.create(new PokeApiSpeciesAdapter(client)
                        .validateResources(25, 9, Collections.emptyList(), null, 4, 1))
                .expectErrorMatches(error -> error instanceof IllegalStateException
                        && error.getMessage().contains("item client is not configured"))
                .verify();
    }

    private PokemonStat stat(String name, int value) {
        PokemonStat pokemonStat = new PokemonStat();
        NamedApiResource<skaro.pokeapi.resource.stat.Stat> stat = new NamedApiResource<>();
        stat.setName(name);
        pokemonStat.setStat(stat);
        pokemonStat.setBaseStat(value);
        return pokemonStat;
    }

    private PokeApiClient pokemonWithCatalogResources() {
        PokeApiClient client = mock(PokeApiClient.class);
        Pokemon pokemon = new Pokemon();
        PokemonAbility staticAbility = new PokemonAbility();
        NamedApiResource<skaro.pokeapi.resource.ability.Ability> ability = new NamedApiResource<>();
        ability.setUrl("https://pokeapi.co/api/v2/ability/9/");
        staticAbility.setAbility(ability);
        pokemon.setAbilities(Collections.singletonList(staticAbility));
        PokemonMove thunderShock = new PokemonMove();
        NamedApiResource<Move> move = new NamedApiResource<>();
        move.setUrl("https://pokeapi.co/api/v2/move/84/");
        thunderShock.setMove(move);
        pokemon.setMoves(Collections.singletonList(thunderShock));
        when(client.getResource(Pokemon.class, "25")).thenReturn(Mono.just(pokemon));
        when(client.getResource(LocationArea.class, "1")).thenReturn(Mono.just(mock(LocationArea.class)));
        return client;
    }

    private WebClient itemClient(HttpStatus status) {
        ExchangeFunction exchange = request -> {
            String body = status == HttpStatus.OK
                    ? "{\"id\":4,\"name\":\"poke-ball\",\"category\":{\"name\":\"standard-balls\"}}"
                    : "{}";
            return Mono.just(ClientResponse.create(status)
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .build());
        };
        return WebClient.builder().baseUrl("https://pokeapi.test/api/v2/").exchangeFunction(exchange).build();
    }
}
