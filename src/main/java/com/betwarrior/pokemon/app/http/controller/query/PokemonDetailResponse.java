package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.summary.PokemonDetail;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class PokemonDetailResponse {
    public final UUID id;
    public final UUID ownerTrainerId;
    public final int speciesId;
    public final String location;
    public final int slot;
    public final Map<String, Integer> baseStats;
    public final Map<String, Integer> individualValues;
    public final Map<String, Integer> effortValues;
    public final String nature;
    public final int abilityId;
    public final String gender;
    public final boolean shiny;
    public final UUID originalTrainerId;
    public final int pokeballId;
    public final LocalDate capturedOn;
    public final int initialLevel;
    public final int originLocationId;
    public final List<Integer> moves;
    public final Integer equippedItemId;
    public final String speciesName;
    public final List<String> types;
    public final String sprite;

    public PokemonDetailResponse(PokemonDetail detail) {
        Pokemon pokemon = detail.pokemon();
        id = pokemon.id().value();
        ownerTrainerId = pokemon.ownerTrainerId().value();
        speciesId = pokemon.species().id().value();
        location = pokemon.location().name();
        slot = pokemon.slot();
        baseStats = stats(pokemon.species().baseStats().asMap());
        individualValues = stats(pokemon.individualValues().asMap());
        effortValues = stats(pokemon.effortValues().asMap());
        nature = pokemon.nature().name();
        abilityId = pokemon.ability().id().value();
        gender = pokemon.gender().name();
        shiny = pokemon.shiny().isShiny();
        originalTrainerId = pokemon.captureMetadata().originalTrainerId().value();
        pokeballId = pokemon.captureMetadata().pokeballId().value();
        capturedOn = pokemon.captureMetadata().capturedOn();
        initialLevel = pokemon.captureMetadata().initialLevel();
        originLocationId = pokemon.captureMetadata().originLocationId().value();
        moves = pokemon.moves().moves().stream().map(idValue -> idValue.value()).collect(Collectors.toList());
        equippedItemId = pokemon.equippedItem() == null ? null : pokemon.equippedItem().id().value();
        speciesName = detail.species().map(value -> value.name()).orElse(null);
        types = detail.species().map(value -> value.types()).orElse(null);
        sprite = detail.species().map(value -> value.frontDefaultSprite()).orElse(null);
    }

    private static Map<String, Integer> stats(Map<com.betwarrior.pokemon.domain.model.stats.Stat, Integer> values) {
        return values.entrySet().stream().collect(Collectors.toMap(entry -> entry.getKey().name(), Map.Entry::getValue));
    }
}
