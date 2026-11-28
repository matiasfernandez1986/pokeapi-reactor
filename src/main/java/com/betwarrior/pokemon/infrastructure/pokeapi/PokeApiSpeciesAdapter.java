package com.betwarrior.pokemon.infrastructure.pokeapi;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import reactor.core.publisher.Mono;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.pokemon.PokemonStat;
import skaro.pokeapi.resource.ability.Ability;
import skaro.pokeapi.resource.move.Move;
import skaro.pokeapi.resource.locationarea.LocationArea;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;

import java.util.EnumMap;
import java.util.Map;

public final class PokeApiSpeciesAdapter implements PokemonSpeciesPort {
    private static final Logger LOGGER = LoggerFactory.getLogger(PokeApiSpeciesAdapter.class);
    private final PokeApiClient client;
    private final WebClient webClient;

    public PokeApiSpeciesAdapter(PokeApiClient client) {
        this(client, null);
    }

    public PokeApiSpeciesAdapter(PokeApiClient client, WebClient webClient) {
        this.client = client;
        this.webClient = webClient;
    }

    public Mono<PokemonSpecies> findById(int id) {
        return client.getResource(Pokemon.class, Integer.toString(id))
                .onErrorResume(WebClientResponseException.NotFound.class, ignored -> Mono.empty())
                .map(pokemon -> new PokemonSpecies(new com.betwarrior.pokemon.domain.model.ExternalResourceId(pokemon.getId()), new BaseStats(toStats(pokemon))));
    }

    @Override
    public Mono<PokemonSpeciesSummary> findSummaryById(int id) {
        return client.getResource(Pokemon.class, Integer.toString(id))
                .onErrorResume(WebClientResponseException.NotFound.class, ignored -> Mono.empty())
                .map(pokemon -> new PokemonSpeciesSummary(
                        new com.betwarrior.pokemon.domain.model.ExternalResourceId(pokemon.getId()),
                        pokemon.getName(),
                        pokemon.getTypes().stream().sorted(java.util.Comparator.comparingInt(skaro.pokeapi.resource.pokemon.PokemonType::getSlot))
                                .map(type -> type.getType().getName()).collect(java.util.stream.Collectors.toList()),
                        new BaseStats(toStats(pokemon)),
                        pokemon.getSprites() == null ? null : pokemon.getSprites().getFrontDefault(),
                        pokemon.getAbilities() == null ? java.util.Collections.emptyList() : pokemon.getAbilities().stream().map(a -> resourceId(a.getAbility().getUrl())).distinct().collect(java.util.stream.Collectors.toList()),
                        pokemon.getMoves() == null ? java.util.Collections.emptyList() : pokemon.getMoves().stream().map(m -> resourceId(m.getMove().getUrl())).distinct().collect(java.util.stream.Collectors.toList())));
    }

    @Override
    public Mono<ItemCatalogEntry> findItemById(int id) {
        return itemById(id).onErrorResume(WebClientResponseException.NotFound.class, ignored -> Mono.empty())
                .map(value -> new ItemCatalogEntry(
                        new com.betwarrior.pokemon.domain.model.ExternalResourceId(value.path("id").asInt(id)),
                        value.path("name").asText(),
                        value.path("category").path("name").asText(null)));
    }

    @Override
    public Mono<LocationAreaCatalogEntry> findLocationAreaById(int id) {
        return client.getResource(LocationArea.class, Integer.toString(id))
                .onErrorResume(WebClientResponseException.NotFound.class, ignored -> Mono.empty())
                .map(value -> new LocationAreaCatalogEntry(
                        new com.betwarrior.pokemon.domain.model.ExternalResourceId(id), value.getName()));
    }

    @Override
    public Mono<Void> validateResources(int speciesId, int abilityId, java.util.List<Integer> moveIds,
            Integer itemId, int pokeballId, int locationId) {
        return require(client.getResource(Pokemon.class, Integer.toString(speciesId)), "Unknown species id: " + speciesId)
                .flatMap(pokemon -> {
                    boolean hasAbility = pokemon.getAbilities().stream()
                            .anyMatch(a -> resourceId(a.getAbility().getUrl()) == abilityId);
                    boolean hasMoves = moveIds.stream().allMatch(id -> pokemon.getMoves().stream()
                            .anyMatch(m -> resourceId(m.getMove().getUrl()) == id));
                    if (!hasAbility) return Mono.error(new com.betwarrior.pokemon.domain.model.exception.DomainException("Ability id is not valid for species id: " + abilityId));
                    if (!hasMoves) return Mono.error(new com.betwarrior.pokemon.domain.model.exception.DomainException("One or more move ids are not valid for species id: " + speciesId));
                    Mono<JsonNode> ballResource = itemById(pokeballId);
                    Mono<Void> ball = require(ballResource, "Unknown Poké Ball id: " + pokeballId)
                            .flatMap(found -> {
                                JsonNode category = found.path("category").path("name");
                                boolean ballCategory = category.isTextual() && category.asText().contains("ball");
                                return ballCategory ? Mono.<Void>empty() : Mono.error(new com.betwarrior.pokemon.domain.model.exception.DomainException("Item id is not a Poké Ball: " + pokeballId));
                            });
                    Mono<Void> item = itemId == null ? Mono.empty() : require(itemById(itemId), "Unknown item id: " + itemId).then();
                    Mono<Void> location = require(client.getResource(LocationArea.class, Integer.toString(locationId)), "Unknown location area id: " + locationId).then();
                    return Mono.when(ball, item, location)
                            .doOnError(error -> LOGGER.error("PokéAPI resource validation failed", error));
                });
    }

    private Mono<JsonNode> itemById(int id) {
        if (webClient == null) {
            return Mono.error(new IllegalStateException("PokéAPI item client is not configured"));
        }
        return webClient.get().uri("item/{id}", id).retrieve().bodyToMono(JsonNode.class);
    }

    private <T> Mono<T> require(Mono<T> resource, String error) {
        return resource.onErrorResume(WebClientResponseException.NotFound.class, ignored -> Mono.empty())
                .switchIfEmpty(Mono.error(new com.betwarrior.pokemon.domain.model.exception.DomainException(error)));
    }

    private int resourceId(String url) {
        String path = url.replaceAll("/+$", "");
        return Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
    }

    private Map<Stat, Integer> toStats(Pokemon pokemon) {
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (PokemonStat ps : pokemon.getStats()) {
            String key = ps.getStat().getName().replace("-", "_").toUpperCase();
            if ("SPECIAL_ATTACK".equals(key)
                    || "SPECIAL_DEFENSE".equals(key)
                    || "HP".equals(key)
                    || "ATTACK".equals(key)
                    || "DEFENSE".equals(key)
                    || "SPEED".equals(key)) {
                values.put(Stat.valueOf(key), ps.getBaseStat());
            }
        }
        return values;
    }
}
