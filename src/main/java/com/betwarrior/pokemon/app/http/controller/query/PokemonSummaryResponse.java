package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.summary.PokemonSummary;

import java.util.List;
import java.util.UUID;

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
    }
}
