package com.betwarrior.pokemon.domain.usecase;

import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import com.betwarrior.pokemon.domain.model.exception.SpeciesEnrichmentUnavailableException;
import com.betwarrior.pokemon.domain.model.summary.PokemonDetail;
import com.betwarrior.pokemon.domain.service.PokemonRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import reactor.core.publisher.Mono;

import java.util.Optional;

public class GetPokemonDetailUseCase {
    private final PokemonRepository repository;
    private final PokemonSpeciesPort speciesPort;

    public GetPokemonDetailUseCase(PokemonRepository repository, PokemonSpeciesPort speciesPort) {
        this.repository = repository;
        this.speciesPort = speciesPort;
    }

    public Mono<PokemonDetail> get(PokemonId id) {
        return repository.findById(id)
                .switchIfEmpty(Mono.error(new PokemonNotFoundException(id.value().toString())))
                .flatMap(pokemon -> speciesPort.findSummaryById(pokemon.species().id().value())
                        .map(Optional::of)
                        // The owned record is authoritative for this query; catalogue enrichment is best effort.
                        .onErrorResume(SpeciesEnrichmentUnavailableException.class,
                                error -> Mono.just(Optional.empty()))
                        .defaultIfEmpty(Optional.empty())
                        .map(species -> new PokemonDetail(pokemon, species.orElse(null))));
    }

    public Mono<PokemonDetail> get(PokemonId id, TrainerId owner) {
        return repository.findById(id, owner)
                .switchIfEmpty(Mono.error(new PokemonNotFoundException(id.value().toString())))
                .flatMap(pokemon -> speciesPort.findSummaryById(pokemon.species().id().value())
                        .map(Optional::of)
                        .onErrorResume(SpeciesEnrichmentUnavailableException.class, error -> Mono.just(Optional.empty()))
                        .defaultIfEmpty(Optional.empty())
                        .map(species -> new PokemonDetail(pokemon, species.orElse(null))));
    }
}
