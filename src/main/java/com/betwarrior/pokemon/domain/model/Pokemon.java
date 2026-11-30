package com.betwarrior.pokemon.domain.model;

import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageCapacity;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;

import java.util.Objects;

public final class Pokemon {
    private final PokemonId id;
    private final TrainerId ownerTrainerId;
    private final PokemonSpecies species;
    private final IndividualValues individualValues;
    private final EffortValues effortValues;
    private final Nature nature;
    private final Ability ability;
    private final Gender gender;
    private final Shiny shiny;
    private final CaptureMetadata captureMetadata;
    private final MoveSet moves;
    private final EquippedItem equippedItem;
    private final StorageLocation location;
    private final int slot;

    public Pokemon(
            PokemonId id,
            PokemonSpecies species,
            IndividualValues individualValues,
            EffortValues effortValues,
            Nature nature,
            Ability ability,
            Gender gender,
            Shiny shiny,
            CaptureMetadata captureMetadata,
            MoveSet moves,
            EquippedItem equippedItem,
            StorageLocation location,
            int slot) {
        this(id, captureMetadata == null ? null : captureMetadata.originalTrainerId(), species, individualValues,
                effortValues, nature, ability, gender, shiny, captureMetadata, moves, equippedItem, location, slot);
    }

    public Pokemon(
            PokemonId id,
            TrainerId ownerTrainerId,
            PokemonSpecies species,
            IndividualValues individualValues,
            EffortValues effortValues,
            Nature nature,
            Ability ability,
            Gender gender,
            Shiny shiny,
            CaptureMetadata captureMetadata,
            MoveSet moves,
            EquippedItem equippedItem,
            StorageLocation location,
            int slot) {
        this.id = Objects.requireNonNull(id, "id");
        this.ownerTrainerId = Objects.requireNonNull(ownerTrainerId, "ownerTrainerId");
        this.species = Objects.requireNonNull(species, "species");
        this.individualValues = Objects.requireNonNull(individualValues, "individualValues");
        this.effortValues = Objects.requireNonNull(effortValues, "effortValues");
        this.nature = Objects.requireNonNull(nature, "nature");
        this.ability = Objects.requireNonNull(ability, "ability");
        this.gender = Objects.requireNonNull(gender, "gender");
        this.shiny = Objects.requireNonNull(shiny, "shiny");
        this.captureMetadata = Objects.requireNonNull(captureMetadata, "captureMetadata");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.equippedItem = equippedItem;
        this.location = Objects.requireNonNull(location, "location");
        int capacity = location.capacity();
        if (slot < StorageCapacity.FIRST_SLOT || slot >= capacity) {
            throw new DomainException(
                    "Slot must be between " + StorageCapacity.FIRST_SLOT
                            + " and " + (capacity - 1) + " for " + location);
        }
        this.slot = slot;
    }

    public Pokemon withMoves(MoveSet newMoves) {
        return copy(Objects.requireNonNull(newMoves, "moves"), equippedItem, location, slot);
    }

    public Pokemon withEquippedItem(EquippedItem newItem) {
        return copy(moves, newItem, location, slot);
    }

    public Pokemon withoutEquippedItem() {
        return copy(moves, null, location, slot);
    }

    public Pokemon withLocation(StorageLocation newLocation, int newSlot) {
        return copy(moves, equippedItem, Objects.requireNonNull(newLocation, "location"), newSlot);
    }

    private Pokemon copy(MoveSet newMoves, EquippedItem newItem, StorageLocation newLocation, int newSlot) {
        return new Pokemon(
                id,
                ownerTrainerId,
                species,
                individualValues,
                effortValues,
                nature,
                ability,
                gender,
                shiny,
                captureMetadata,
                newMoves,
                newItem,
                newLocation,
                newSlot);
    }

    public PokemonId id() {
        return id;
    }

    public TrainerId ownerTrainerId() {
        return ownerTrainerId;
    }

    public PokemonSpecies species() {
        return species;
    }

    public IndividualValues individualValues() {
        return individualValues;
    }

    public EffortValues effortValues() {
        return effortValues;
    }

    public Nature nature() {
        return nature;
    }

    public Ability ability() {
        return ability;
    }

    public Gender gender() {
        return gender;
    }

    public Shiny shiny() {
        return shiny;
    }

    public CaptureMetadata captureMetadata() {
        return captureMetadata;
    }

    public MoveSet moves() {
        return moves;
    }

    public EquippedItem equippedItem() {
        return equippedItem;
    }

    public StorageLocation location() {
        return location;
    }

    public int slot() {
        return slot;
    }
}
