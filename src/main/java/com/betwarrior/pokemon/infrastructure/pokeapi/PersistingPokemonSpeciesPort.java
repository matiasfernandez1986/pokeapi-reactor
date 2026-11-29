package com.betwarrior.pokemon.infrastructure.pokeapi;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.catalog.ItemCatalogEntry;
import com.betwarrior.pokemon.domain.model.catalog.LocationAreaCatalogEntry;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.exception.SpeciesEnrichmentUnavailableException;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.service.ItemCatalogRepository;
import com.betwarrior.pokemon.domain.service.LocationAreaCatalogRepository;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesPort;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
import reactor.core.publisher.Mono;

/**
 * Local-first decorator that stores translated PokéAPI species data on cache miss.
 */
public final class PersistingPokemonSpeciesPort implements PokemonSpeciesPort {
    private final PokemonSpeciesPort external;
    private final PokemonSpeciesRepository local;
    private final ItemCatalogRepository items;
    private final LocationAreaCatalogRepository locations;

    public PersistingPokemonSpeciesPort(PokemonSpeciesPort external, PokemonSpeciesRepository local) {
        this(external, local, new com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryItemCatalogRepository(),
                new com.betwarrior.pokemon.infrastructure.persistence.memory.InMemoryLocationAreaCatalogRepository());
    }

    public PersistingPokemonSpeciesPort(PokemonSpeciesPort external, PokemonSpeciesRepository local,
                                        ItemCatalogRepository items, LocationAreaCatalogRepository locations) {
        this.external = external;
        this.local = local;
        this.items = items;
        this.locations = locations;
    }

    @Override
    public Mono<PokemonSpecies> findById(int id) {
        return findSummaryById(id).map(summary -> new PokemonSpecies(summary.id(), summary.baseStats()));
    }

    @Override
    public Mono<PokemonSpeciesSummary> findSummaryById(int id) {
        return local.findById(id).flatMap(cached -> {
            // Older catalog rows predate capture-resource relationships; hydrate those once.
            if (!cached.abilityIds().isEmpty() && !cached.moveIds().isEmpty()) return Mono.just(cached);
            return fetchExternal(id).flatMap(local::save);
        }).switchIfEmpty(Mono.defer(() -> fetchExternal(id).flatMap(local::save)));
    }

    private Mono<PokemonSpeciesSummary> fetchExternal(int id) {
        return external.findSummaryById(id)
                .onErrorMap(error -> new SpeciesEnrichmentUnavailableException(id, error));
    }

    @Override
    public Mono<Void> validateResources(int speciesId, int abilityId, java.util.List<Integer> moveIds,
                                        Integer itemId, int pokeballId, int locationId) {
        return findSummaryById(speciesId)
                .switchIfEmpty(Mono.error(new DomainException("Unknown species id: " + speciesId)))
                .flatMap(species -> {
                    if (!species.abilityIds().contains(abilityId))
                        return Mono.error(new DomainException("Ability id is not valid for species id: " + abilityId));
                    if (!species.moveIds().containsAll(moveIds))
                        return Mono.error(new DomainException("One or more move ids are not valid for species id: " + speciesId));
                    Mono<Void> ball = findItem(pokeballId).switchIfEmpty(Mono.error(new DomainException("Unknown Poké Ball id: " + pokeballId)))
                            .flatMap(value -> value.isPokeBall() ? Mono.empty() : Mono.error(new DomainException("Item id is not a Poké Ball: " + pokeballId)));
                    Mono<Void> item = itemId == null ? Mono.empty() : findItem(itemId)
                            .switchIfEmpty(Mono.error(new DomainException("Unknown item id: " + itemId))).then();
                    Mono<Void> location = findLocation(locationId)
                            .switchIfEmpty(Mono.error(new DomainException("Unknown location area id: " + locationId))).then();
                    return Mono.when(ball, item, location);
                });
    }

    private Mono<ItemCatalogEntry> findItem(int id) {
        return items.findById(id).switchIfEmpty(Mono.defer(() -> external.findItemById(id).flatMap(items::save)));
    }

    private Mono<LocationAreaCatalogEntry> findLocation(int id) {
        return locations.findById(id).switchIfEmpty(Mono.defer(() -> external.findLocationAreaById(id).flatMap(locations::save)));
    }
}
