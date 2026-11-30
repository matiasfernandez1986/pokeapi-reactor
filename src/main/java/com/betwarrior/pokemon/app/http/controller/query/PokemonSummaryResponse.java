package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.summary.PokemonSummary;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class PokemonSummaryResponse {
    public final UUID id;
    public final UUID ownerTrainerId;
    public final int speciesId;
    public final String location;
    public final int slot;
    public final String speciesName;
    public final List<String> types;
    public final java.util.Map<String, Integer> baseStats;
    public final String sprite;
    public final Map<String, Integer> individualValues;
    public final Map<String, Integer> effortValues;
    public final String nature;
    public final int abilityId;
    public final String gender;
    public final boolean shiny;
    public final UUID originalTrainerId;
    public final int pokeballId;
    public final java.time.LocalDate capturedOn;
    public final int initialLevel;
    public final int originLocationId;
    public final List<Integer> moves;
    public final Integer equippedItemId;

    public PokemonSummaryResponse(PokemonSummary summary) {
        Pokemon p = summary.pokemon();
        id = p.id().value();
        ownerTrainerId = p.ownerTrainerId().value();
        speciesId = p.species().id().value();
        location = p.location().name();
        slot = p.slot();
        speciesName = summary.species().name();
        types = summary.species().types();
        baseStats = summary.species().baseStats().asMap().entrySet().stream().collect(java.util.stream.Collectors.toMap(e -> e.getKey().name(), java.util.Map.Entry::getValue));
        sprite = summary.species().frontDefaultSprite();
        individualValues = stats(p.individualValues().asMap());
        effortValues = stats(p.effortValues().asMap());
        nature = p.nature().name();
        abilityId = p.ability().id().value();
        gender = p.gender().name();
        shiny = p.shiny().isShiny();
        originalTrainerId = p.captureMetadata().originalTrainerId().value();
        pokeballId = p.captureMetadata().pokeballId().value();
        capturedOn = p.captureMetadata().capturedOn();
        initialLevel = p.captureMetadata().initialLevel();
        originLocationId = p.captureMetadata().originLocationId().value();
        moves = p.moves().moves().stream().map(value -> value.value()).collect(Collectors.toList());
        equippedItemId = p.equippedItem() == null ? null : p.equippedItem().id().value();
    }

    private static Map<String, Integer> stats(Map<com.betwarrior.pokemon.domain.model.stats.Stat, Integer> values) {
        return values.entrySet().stream().collect(Collectors.toMap(entry -> entry.getKey().name(), Map.Entry::getValue));
    }
}
