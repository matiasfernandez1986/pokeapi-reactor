package com.betwarrior.pokemon.support;

import com.betwarrior.pokemon.domain.model.*;
import com.betwarrior.pokemon.domain.model.capture.*;
import com.betwarrior.pokemon.domain.model.genetics.*;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.*;
import com.betwarrior.pokemon.domain.model.storage.*;
import java.time.LocalDate;
import java.util.*;

public final class StorageTestFixtures {
    public static Pokemon pokemon(StorageLocation location, int slot) {
        Map<Stat, Integer> base = new EnumMap<>(Stat.class);
        Map<Stat, Integer> ivs = new EnumMap<>(Stat.class);
        Map<Stat, Integer> evs = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            base.put(stat, 45); ivs.put(stat, 10); evs.put(stat, 2);
        }
        return new Pokemon(new PokemonId(UUID.randomUUID()),
                new PokemonSpecies(new ExternalResourceId(54), new BaseStats(base)),
                new IndividualValues(ivs), new EffortValues(evs), Nature.HARDY,
                new Ability(new ExternalResourceId(6)), Gender.FEMALE, new Shiny(true),
                new CaptureMetadata(new TrainerId(UUID.fromString("22222222-2222-4222-8222-222222222222")),
                        new ExternalResourceId(3), LocalDate.parse("2026-11-28"), 14, new ExternalResourceId(1)),
                new MoveSet(Collections.singletonList(new ExternalResourceId(55))),
                new EquippedItem(new ExternalResourceId(132)), location, slot);
    }
}
