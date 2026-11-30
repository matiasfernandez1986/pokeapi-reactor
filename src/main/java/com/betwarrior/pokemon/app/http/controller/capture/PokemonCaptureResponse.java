package com.betwarrior.pokemon.app.http.controller.capture;

import com.betwarrior.pokemon.domain.model.Pokemon;

import java.util.UUID;

public class PokemonCaptureResponse {
    public final UUID id;
    public final UUID ownerTrainerId;
    public final int speciesId;
    public final String location;
    public final int slot;

    public PokemonCaptureResponse(Pokemon p) {
        id = p.id().value();
        ownerTrainerId = p.ownerTrainerId().value();
        speciesId = p.species().id().value();
        location = p.location().name();
        slot = p.slot();
    }
}
