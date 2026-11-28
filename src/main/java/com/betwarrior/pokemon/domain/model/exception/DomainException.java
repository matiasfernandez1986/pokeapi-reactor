package com.betwarrior.pokemon.domain.model.exception;

public final class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
