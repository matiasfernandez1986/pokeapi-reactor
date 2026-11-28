package com.betwarrior.pokemon.domain.model.capture;

import java.time.LocalDate;
import java.util.Objects;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public final class CaptureMetadata {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 100;

    private final String originalTrainer;
    private final String pokeball;
    private final LocalDate capturedOn;
    private final int initialLevel;
    private final String originLocation;

    public CaptureMetadata(
            String originalTrainer,
            String pokeball,
            LocalDate capturedOn,
            int initialLevel,
            String originLocation) {
        this.originalTrainer = required(originalTrainer, "original trainer");
        this.pokeball = required(pokeball, "Pokeball");
        this.capturedOn = Objects.requireNonNull(capturedOn, "capturedOn");
        if (initialLevel < MIN_LEVEL || initialLevel > MAX_LEVEL) {
            throw new DomainException(
                    "Initial level must be between " + MIN_LEVEL + " and " + MAX_LEVEL);
        }
        this.initialLevel = initialLevel;
        this.originLocation = required(originLocation, "origin location");
    }

    private static String required(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new DomainException("Missing " + label);
        }
        return value.trim();
    }

    public String originalTrainer() {
        return originalTrainer;
    }

    public String pokeball() {
        return pokeball;
    }

    public LocalDate capturedOn() {
        return capturedOn;
    }

    public int initialLevel() {
        return initialLevel;
    }

    public String originLocation() {
        return originLocation;
    }
}
