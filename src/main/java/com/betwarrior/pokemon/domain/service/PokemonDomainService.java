package com.betwarrior.pokemon.domain.service;

import java.util.List;
import java.util.Map;

import com.betwarrior.pokemon.domain.model.Ability;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.PokemonSpecies;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.capture.Shiny;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;

/** Assembles a Pokemon from domain values that enforce their own invariants. */
public final class PokemonDomainService {
    public Pokemon assemble(
            PokemonId id,
            int speciesId,
            Map<Stat, Integer> baseStats,
            Map<Stat, Integer> individualValues,
            Map<Stat, Integer> effortValues,
            Nature nature,
            int abilityId,
            Gender gender,
            boolean shiny,
            CaptureMetadata captureMetadata,
            List<ExternalResourceId> moves,
            EquippedItem equippedItem,
            StorageLocation location,
            int slot) {
        return new Pokemon(
                id,
                new PokemonSpecies(new ExternalResourceId(speciesId), new BaseStats(baseStats)),
                new IndividualValues(individualValues),
                new EffortValues(effortValues),
                nature,
                new Ability(new ExternalResourceId(abilityId)),
                gender,
                new Shiny(shiny),
                captureMetadata,
                new MoveSet(moves),
                equippedItem,
                location,
                slot);
    }
}
