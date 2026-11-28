package com.betwarrior.pokemon.domain.model.exception;

public final class PokemonNotFoundException extends DomainException {
    public PokemonNotFoundException(String id) {
        super("Pokemon not found: " + id);
    }
}
