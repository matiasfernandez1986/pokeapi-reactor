package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import reactor.core.publisher.Mono;

public interface PokemonSpeciesPort {
    Mono<PokemonSpecies> findById(int id);

    default Mono<ItemCatalogEntry> findItemById(int id) {
        return Mono.error(new UnsupportedOperationException("Item catalog lookup is not implemented"));
    }

    default Mono<LocationAreaCatalogEntry> findLocationAreaById(int id) {
        return Mono.error(new UnsupportedOperationException("Location-area catalog lookup is not implemented"));
    }

    /**
     * Current presentation data; legacy implementations may not support enriched queries.
     */
    default Mono<PokemonSpeciesSummary> findSummaryById(int id) {
        return Mono.error(new UnsupportedOperationException("Species summary lookup is not implemented"));
    }

    /**
     * Validate that referenced catalogue IDs exist and belong to the requested Pokémon where applicable.
     */
    default Mono<Void> validateResources(int speciesId, int abilityId, java.util.List<Integer> moveIds,
                                         Integer itemId, int pokeballId, int locationId) {
        return Mono.empty();
    }
}
