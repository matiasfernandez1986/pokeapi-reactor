package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import com.betwarrior.pokemon.domain.service.PokemonSpeciesRepository;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryPokemonSpeciesRepository implements PokemonSpeciesRepository {
    private final ConcurrentMap<Integer, PokemonSpeciesSummary> species = new ConcurrentHashMap<>();

    @Override
    public Mono<PokemonSpeciesSummary> findById(int externalId) {
        return Mono.defer(() -> Mono.justOrEmpty(species.get(externalId)));
    }

    @Override
    public Mono<PokemonSpeciesSummary> save(PokemonSpeciesSummary value) {
        return Mono.fromSupplier(() -> species.compute(value.id().value(), (id, current) -> {
            if (current == null || !value.abilityIds().isEmpty() || !value.moveIds().isEmpty()) return value;
            return new PokemonSpeciesSummary(value.id(), value.name(), value.types(), value.baseStats(),
                    value.frontDefaultSprite(), current.abilityIds(), current.moveIds());
        }));
    }
}
