package com.betwarrior.pokemon.domain.model.capture;

import java.time.LocalDate;
import java.util.Objects;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.TrainerId;

public final class CaptureMetadata {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 100;

    private final TrainerId originalTrainerId;
    private final ExternalResourceId pokeballId;
    private final LocalDate capturedOn;
    private final int initialLevel;
    private final ExternalResourceId originLocationId;

    public CaptureMetadata(
            TrainerId originalTrainerId,
            ExternalResourceId pokeballId,
            LocalDate capturedOn,
            int initialLevel,
            ExternalResourceId originLocationId) {
        this.originalTrainerId = Objects.requireNonNull(originalTrainerId, "originalTrainerId");
        this.pokeballId = Objects.requireNonNull(pokeballId, "pokeballId");
        this.capturedOn = Objects.requireNonNull(capturedOn, "capturedOn");
        if (initialLevel < MIN_LEVEL || initialLevel > MAX_LEVEL) {
            throw new DomainException(
                    "Initial level must be between " + MIN_LEVEL + " and " + MAX_LEVEL);
        }
        this.initialLevel = initialLevel;
        this.originLocationId = Objects.requireNonNull(originLocationId, "originLocationId");
    }

    public TrainerId originalTrainerId() {
        return originalTrainerId;
    }

    public ExternalResourceId pokeballId() {
        return pokeballId;
    }

    public LocalDate capturedOn() {
        return capturedOn;
    }

    public int initialLevel() {
        return initialLevel;
    }

    public ExternalResourceId originLocationId() {
        return originLocationId;
    }
}
