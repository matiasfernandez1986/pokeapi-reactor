package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import java.util.Comparator;
import reactor.core.publisher.Flux;

public class GetBoxUseCase {
    private final PokemonRepository repository;
    public GetBoxUseCase(PokemonRepository repository) {
        this.repository = repository;
    }
    public Flux<Pokemon> get() {
        return repository.findByLocation(StorageLocation.BOX)
                .sort(Comparator.comparingInt(Pokemon::slot));
    }
}
