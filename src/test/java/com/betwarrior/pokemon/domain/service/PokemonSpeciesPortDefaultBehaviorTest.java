package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PokemonSpeciesPortDefaultBehaviorTest {
    @Test
    void givenLegacyPortWhenItemLookupIsUnsupportedThenFailsExplicitly() {
        PokemonSpeciesPort port = id -> Mono.empty();
        StepVerifier.create(port.findItemById(4))
                .expectErrorMatches(error -> error instanceof UnsupportedOperationException
                        && error.getMessage().contains("Item catalog lookup is not implemented"))
                .verify();
    }

    @Test
    void givenLegacyPortWhenLocationLookupIsUnsupportedThenFailsExplicitly() {
        PokemonSpeciesPort port = id -> Mono.empty();
        StepVerifier.create(port.findLocationAreaById(1))
                .expectErrorMatches(error -> error instanceof UnsupportedOperationException
                        && error.getMessage().contains("Location-area catalog lookup is not implemented"))
                .verify();
    }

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
        PokemonSpeciesPort port = id -> Mono.empty();

        StepVerifier.create(port.validateResources(25, 9, java.util.Collections.emptyList(), null, 4, 1))
                .verifyComplete();
    }
}
