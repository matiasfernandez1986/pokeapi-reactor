package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;
import com.betwarrior.pokemon.domain.model.summary.PokemonSummary;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import java.util.Comparator;
import reactor.core.publisher.Flux;

public class GetTeamUseCase {
    private final PokemonRepository repository;
    private final PokemonSpeciesPort speciesPort;
    public GetTeamUseCase(PokemonRepository repository, PokemonSpeciesPort speciesPort) {
        this.repository = repository;
        this.speciesPort = speciesPort;
    }
    public Flux<PokemonSummary> get() {
        return repository.findByLocation(StorageLocation.ACTIVE_TEAM)
                .sort(Comparator.comparingInt(Pokemon::slot))
                .concatMap(pokemon -> speciesPort.findSummaryById(pokemon.species().id().value())
                        .switchIfEmpty(reactor.core.publisher.Mono.error(new DomainException(
                                "Unknown species id: " + pokemon.species().id().value())))
                        .map(species -> new PokemonSummary(pokemon, species)));
    }
}
