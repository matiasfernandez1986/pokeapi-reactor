package com.betwarrior.pokemon.domain.model.stats;

import java.util.Map;

public final class BaseStats extends StatValues {
    public static final int MIN_VALUE = 1;
    private static final int UNBOUNDED_MAX_VALUE = Integer.MAX_VALUE;

    public BaseStats(Map<Stat, Integer> values) {
        super(values, MIN_VALUE, UNBOUNDED_MAX_VALUE, UNBOUNDED_MAX_VALUE);
    }
}
