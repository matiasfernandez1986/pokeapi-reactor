package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;

import java.util.Collection;

/**
 * Pure storage rules. The caller must keep occupancy stable until the write completes.
 */
public final class PokemonStorageService {
    public Pokemon assignCapture(Pokemon pokemon, Collection<Pokemon> stored) {
        int slot = firstFreeSlot(StorageLocation.ACTIVE_TEAM, stored);
        if (slot >= 0) return pokemon.withLocation(StorageLocation.ACTIVE_TEAM, slot);
        return place(pokemon, StorageLocation.BOX, stored);
    }

    public Pokemon move(Pokemon pokemon, StorageLocation destination, Collection<Pokemon> stored) {
        if (pokemon.location() == destination) {
            throw new DomainException("Pokemon is already in " + destination);
        }
        return place(pokemon, destination, stored);
    }

    private Pokemon place(Pokemon pokemon, StorageLocation destination, Collection<Pokemon> stored) {
        int slot = firstFreeSlot(destination, stored);
        if (slot < 0) throw new DomainException("Storage is full: " + destination);
        return pokemon.withLocation(destination, slot);
    }

    private int firstFreeSlot(StorageLocation destination, Collection<Pokemon> stored) {
        boolean[] occupied = new boolean[destination.capacity()];
        for (Pokemon pokemon : stored) {
            if (pokemon.location() == destination) occupied[pokemon.slot()] = true;
        }
        for (int slot = 0; slot < occupied.length; slot++) {
            if (!occupied[slot]) return slot;
        }
        return -1;
    }
}
