package com.betwarrior.pokemon.infrastructure.identity;

import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.service.PokemonIdGenerator;

import java.util.UUID;

public final class UuidPokemonIdGenerator implements PokemonIdGenerator {
    public PokemonId nextId() {
        return new PokemonId(UUID.randomUUID());
    }
}
