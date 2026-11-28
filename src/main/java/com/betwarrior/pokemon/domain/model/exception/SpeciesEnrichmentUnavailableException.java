package com.betwarrior.pokemon.domain.model.exception;

public final class SpeciesEnrichmentUnavailableException extends RuntimeException {
    public SpeciesEnrichmentUnavailableException(int speciesId, Throwable cause) {
        super("Could not enrich species id: " + speciesId, cause);
    }
}
