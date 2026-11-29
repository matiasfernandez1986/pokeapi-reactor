package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.support.PokemonStorageContract;

class InMemoryPokemonStorageTest extends PokemonStorageContract {
    private final PokemonRepository repository = new InMemoryPokemonRepository();

    @Override
    protected PokemonRepository storageRepository() {
        return repository;
    }

    protected com.betwarrior.pokemon.domain.service.StorageUnitOfWork storageUnitOfWork() {
        return (com.betwarrior.pokemon.domain.service.StorageUnitOfWork) repository;
    }
}
