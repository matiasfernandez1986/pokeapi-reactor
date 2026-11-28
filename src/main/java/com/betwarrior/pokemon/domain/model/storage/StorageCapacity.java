package com.betwarrior.pokemon.domain.model.storage;

public final class StorageCapacity {
    public static final int FIRST_SLOT = 0;
    public static final int ACTIVE_TEAM_SLOTS = 6;
    public static final int BOX_SLOTS = 30;

    private StorageCapacity() {
        throw new AssertionError("Utility class");
    }
}
