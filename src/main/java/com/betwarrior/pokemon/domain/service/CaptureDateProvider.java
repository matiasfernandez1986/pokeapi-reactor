package com.betwarrior.pokemon.domain.service;

import java.time.LocalDate;

/**
 * Supplies the capture date without coupling the domain to a system clock.
 */
public interface CaptureDateProvider {
    LocalDate today();
}
