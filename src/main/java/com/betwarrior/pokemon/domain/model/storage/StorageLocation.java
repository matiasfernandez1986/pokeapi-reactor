package com.betwarrior.pokemon.domain.model.storage;

public enum StorageLocation {
    ACTIVE_TEAM(StorageCapacity.ACTIVE_TEAM_SLOTS),
    BOX(StorageCapacity.BOX_SLOTS);

    private final int capacity;

    StorageLocation(int capacity) {
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }
}
