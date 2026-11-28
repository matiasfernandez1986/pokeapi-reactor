package com.betwarrior.pokemon.domain.model.genetics;

import com.betwarrior.pokemon.domain.model.stats.Stat;

public enum Nature {
    HARDY(null, null),
    LONELY(Stat.ATTACK, Stat.DEFENSE),
    BRAVE(Stat.ATTACK, Stat.SPEED),
    ADAMANT(Stat.ATTACK, Stat.SPECIAL_ATTACK),
    NAUGHTY(Stat.ATTACK, Stat.SPECIAL_DEFENSE),
    BOLD(Stat.DEFENSE, Stat.ATTACK),
    DOCILE(null, null),
    RELAXED(Stat.DEFENSE, Stat.SPEED),
    IMPISH(Stat.DEFENSE, Stat.SPECIAL_ATTACK),
    LAX(Stat.DEFENSE, Stat.SPECIAL_DEFENSE),
    TIMID(Stat.SPEED, Stat.ATTACK),
    HASTY(Stat.SPEED, Stat.DEFENSE),
    SERIOUS(null, null),
    JOLLY(Stat.SPEED, Stat.SPECIAL_ATTACK),
    NAIVE(Stat.SPEED, Stat.SPECIAL_DEFENSE),
    MODEST(Stat.SPECIAL_ATTACK, Stat.ATTACK),
    MILD(Stat.SPECIAL_ATTACK, Stat.DEFENSE),
    QUIET(Stat.SPECIAL_ATTACK, Stat.SPEED),
    BASHFUL(null, null),
    RASH(Stat.SPECIAL_ATTACK, Stat.SPECIAL_DEFENSE),
    CALM(Stat.SPECIAL_DEFENSE, Stat.ATTACK),
    GENTLE(Stat.SPECIAL_DEFENSE, Stat.DEFENSE),
    CAREFUL(Stat.SPECIAL_DEFENSE, Stat.SPECIAL_ATTACK),
    QUIRKY(null, null),
    SASSY(Stat.SPECIAL_DEFENSE, Stat.SPEED);

    public static final double INCREASED_STAT_MULTIPLIER = 1.1d;
    public static final double DECREASED_STAT_MULTIPLIER = 0.9d;
    public static final double NEUTRAL_STAT_MULTIPLIER = 1.0d;

    private final Stat increasedStat;
    private final Stat decreasedStat;

    Nature(Stat increasedStat, Stat decreasedStat) {
        this.increasedStat = increasedStat;
        this.decreasedStat = decreasedStat;
    }

    public Stat increasedStat() {
        return increasedStat;
    }

    public Stat decreasedStat() {
        return decreasedStat;
    }

    public boolean isNeutral() {
        return increasedStat == null;
    }

    public double modifierFor(Stat stat) {
        if (stat == null) {
            throw new IllegalArgumentException("Stat is required");
        }
        if (stat == increasedStat) {
            return INCREASED_STAT_MULTIPLIER;
        }
        if (stat == decreasedStat) {
            return DECREASED_STAT_MULTIPLIER;
        }
        return NEUTRAL_STAT_MULTIPLIER;
    }
}
