package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import reactor.core.publisher.Flux;

import java.util.Comparator;

public class GetBoxUseCase {
    private final PokemonRepository repository;

    public GetBoxUseCase(PokemonRepository repository) {
        this.repository = repository;
    }

    public Flux<Pokemon> get() {
        return repository.findByLocation(StorageLocation.BOX)
                .sort(Comparator.comparingInt(Pokemon::slot));
    }

    public Flux<Pokemon> get(TrainerId owner) {
        return repository.findByLocation(StorageLocation.BOX, owner)
                .sort(Comparator.comparingInt(Pokemon::slot));
    }
}
