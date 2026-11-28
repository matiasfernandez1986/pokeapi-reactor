package com.betwarrior.pokemon.domain.model.capture;

public final class Shiny {
    private final boolean value;

    public Shiny(boolean value) {
        this.value = value;
    }

    public boolean isShiny() {
        return value;
    }
}
