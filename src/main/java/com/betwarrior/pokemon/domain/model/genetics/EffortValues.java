package com.betwarrior.pokemon.domain.model.genetics;

import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.stats.StatValues;

import java.util.Map;

public final class EffortValues extends StatValues {
    public static final int MIN_VALUE = 0;
    public static final int MAX_PER_STAT = 252;
    public static final int MAX_TOTAL = 510;

    public EffortValues(Map<Stat, Integer> values) {
        super(values, MIN_VALUE, MAX_PER_STAT, MAX_TOTAL);
    }
}
