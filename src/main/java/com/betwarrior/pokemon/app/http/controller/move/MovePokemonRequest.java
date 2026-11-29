package com.betwarrior.pokemon.app.http.controller.move;

import com.betwarrior.pokemon.domain.model.storage.StorageLocation;

import javax.validation.constraints.NotNull;

public final class MovePokemonRequest {
    @NotNull
    private StorageLocation location;

    public StorageLocation getLocation() {
        return location;
    }

    public void setLocation(StorageLocation location) {
        this.location = location;
    }
}
