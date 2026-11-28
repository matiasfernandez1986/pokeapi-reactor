package com.betwarrior.pokemon.infrastructure.pokeapi;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
import reactor.core.publisher.Mono;

/** Local-first decorator that stores translated PokéAPI species data on cache miss. */
public final class PersistingPokemonSpeciesPort implements PokemonSpeciesPort {
    private final PokemonSpeciesPort external;
    private final PokemonSpeciesRepository local;

    public PersistingPokemonSpeciesPort(PokemonSpeciesPort external, PokemonSpeciesRepository local) {
        this.external = external;
        this.local = local;
    }

    @Override
    public Mono<PokemonSpecies> findById(int id) {
        return findSummaryById(id).map(summary -> new PokemonSpecies(summary.id(), summary.baseStats()));
    }

    @Override
    public Mono<PokemonSpeciesSummary> findSummaryById(int id) {
        return local.findById(id).switchIfEmpty(Mono.defer(() -> external.findSummaryById(id)
                .flatMap(local::save)));
    }

    @Override
    public Mono<Void> validateResources(int speciesId, int abilityId, java.util.List<Integer> moveIds,
            Integer itemId, int pokeballId, int locationId) {
        return external.validateResources(speciesId, abilityId, moveIds, itemId, pokeballId, locationId);
    }
}
