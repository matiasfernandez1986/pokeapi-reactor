package com.betwarrior.pokemon.infrastructure.clock;

import java.time.LocalDate;

import com.betwarrior.pokemon.domain.service.CaptureDateProvider;

public final class SystemCaptureDateProvider implements CaptureDateProvider {
    @Override
    public LocalDate today() {
        return LocalDate.now();
    }
}
