package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonSummary;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import reactor.core.publisher.Flux;

import java.util.Comparator;

public class GetTeamUseCase {
    private final PokemonRepository repository;
    private final PokemonSpeciesPort speciesPort;

    public GetTeamUseCase(PokemonRepository repository, PokemonSpeciesPort speciesPort) {
        this.repository = repository;
        this.speciesPort = speciesPort;
    }

    public Flux<PokemonSummary> get() {
        return compose(repository.findByLocation(StorageLocation.ACTIVE_TEAM));
    }

    public Flux<PokemonSummary> get(TrainerId owner) {
        return compose(repository.findByLocation(StorageLocation.ACTIVE_TEAM, owner));
    }

    private Flux<PokemonSummary> compose(Flux<Pokemon> pokemonStream) {
        return pokemonStream
                .sort(Comparator.comparingInt(Pokemon::slot))
                .concatMap(pokemon -> speciesPort.findSummaryById(pokemon.species().id().value())
                        .switchIfEmpty(reactor.core.publisher.Mono.error(new DomainException(
                                "Unknown species id: " + pokemon.species().id().value())))
                        .map(species -> new PokemonSummary(pokemon, species)));
    }
}
