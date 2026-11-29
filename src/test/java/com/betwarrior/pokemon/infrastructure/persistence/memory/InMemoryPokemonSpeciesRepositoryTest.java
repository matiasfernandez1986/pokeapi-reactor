package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryPokemonSpeciesRepositoryTest {
    private final InMemoryPokemonSpeciesRepository repository = new InMemoryPokemonSpeciesRepository();

    @Test
    void givenUnknownSpeciesWhenQueriedThenReturnsEmpty() {
        StepVerifier.create(repository.findById(25)).verifyComplete();
    }

    @Test
    void givenSpeciesWhenSavedThenCanBeReadAndUpsertedByExternalId() {
        PokemonSpeciesSummary first = species("pikachu");
        PokemonSpeciesSummary updated = species("raichu");
        StepVerifier.create(repository.save(first).then(repository.save(updated)).then(repository.findById(25)))
                .assertNext(value -> assertThat(value.name()).isEqualTo("raichu"))
                .verifyComplete();
    }

    private PokemonSpeciesSummary species(String name) {
        EnumMap<Stat, Integer> stats = new EnumMap<>(Stat.class);
        Arrays.stream(Stat.values()).forEach(stat -> stats.put(stat, 1));
        return new PokemonSpeciesSummary(new ExternalResourceId(25), name, Collections.singletonList("electric"),
                new BaseStats(stats), null);
    }
}
