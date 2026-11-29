package com.betwarrior.pokemon.infrastructure.clock;

import com.betwarrior.pokemon.domain.service.CaptureDateProvider;

import java.time.LocalDate;

public final class SystemCaptureDateProvider implements CaptureDateProvider {
    @Override
    public LocalDate today() {
        return LocalDate.now();
    }
}
