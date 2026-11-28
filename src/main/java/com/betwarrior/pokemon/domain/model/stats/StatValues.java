package com.betwarrior.pokemon.domain.model.stats;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public abstract class StatValues {
    private final Map<Stat, Integer> values;

    protected StatValues(Map<Stat, Integer> values, int minimum, int perStatMaximum, int totalMaximum) {
        Objects.requireNonNull(values, "values");
        if (values.size() != Stat.values().length
                || !values.keySet().containsAll(Arrays.asList(Stat.values()))) {
            throw new DomainException("All " + Stat.values().length + " stats are required");
        }
        EnumMap<Stat, Integer> copy = new EnumMap<>(Stat.class);
        int total = 0;
        for (Stat stat : Stat.values()) {
            Integer value = Objects.requireNonNull(values.get(stat), "value " + stat);
            if (value < minimum || value > perStatMaximum) {
                throw new DomainException("Value out of range for " + stat + ": " + value);
            }
            copy.put(stat, value);
            total += value;
        }
        if (total > totalMaximum) {
            throw new DomainException("Stat total exceeds " + totalMaximum);
        }
        this.values = Collections.unmodifiableMap(copy);
    }

    public int get(Stat stat) {
        return values.get(Objects.requireNonNull(stat, "stat"));
    }

    public Map<Stat, Integer> asMap() {
        return values;
    }

    public int total() {
        return values.values().stream().mapToInt(Integer::intValue).sum();
    }
}
