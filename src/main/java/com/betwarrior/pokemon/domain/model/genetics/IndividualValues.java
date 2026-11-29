package com.betwarrior.pokemon.domain.model.genetics;

import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.stats.StatValues;

import java.util.Map;

public final class IndividualValues extends StatValues {
    public static final int MIN_VALUE = 0;
    public static final int MAX_VALUE = 31;
    public static final int MAX_TOTAL = Stat.values().length * MAX_VALUE;

    public IndividualValues(Map<Stat, Integer> values) {
        super(values, MIN_VALUE, MAX_VALUE, MAX_TOTAL);
    }
}
