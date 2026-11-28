package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.PokemonId;

public interface PokemonIdGenerator {
    PokemonId nextId();
}
