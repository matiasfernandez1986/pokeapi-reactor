package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.summary.PokemonSpeciesSummary;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import org.junit.jupiter.api.Test;

class PokemonSpeciesPortDefaultBehaviorTest {
    @Test
    void givenLegacyPortWhenSummaryLookupIsUnsupportedThenFailsExplicitly() {
        PokemonSpeciesPort port = id -> Mono.empty();

        StepVerifier.create(port.findSummaryById(25))
                .expectErrorMatches(error -> error instanceof UnsupportedOperationException
                        && error.getMessage().contains("Species summary lookup is not implemented"))
                .verify();
    }

    @Test
    void givenLegacyPortWhenResourcesValidatedThenDefaultsToNoOp() {
        PokemonSpeciesPort port = id -> Mono.<PokemonSpecies>empty();

        StepVerifier.create(port.validateResources(25, 9, java.util.Collections.emptyList(), null, 4, 1))
                .verifyComplete();
    }
}
