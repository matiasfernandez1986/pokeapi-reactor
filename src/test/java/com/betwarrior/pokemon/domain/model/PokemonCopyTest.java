package com.betwarrior.pokemon.domain.model;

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
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PokemonCopyTest {
    @Test
    void copyOperationsPreserveIdentityAndMetadataWhileChangingRequestedState() {
        Pokemon original = pokemon();
        MoveSet replacementMoves = new MoveSet(Collections.singletonList(new ExternalResourceId(84)));

        Pokemon withMoves = original.withMoves(replacementMoves);
        Pokemon withItem = withMoves.withEquippedItem(new EquippedItem(new ExternalResourceId(132)));
        Pokemon withoutItem = withItem.withoutEquippedItem();
        Pokemon movedToBox = withItem.withLocation(StorageLocation.BOX, 2);

        assertThat(withMoves.moves()).isEqualTo(replacementMoves);
        assertThat(withItem.equippedItem().id().value()).isEqualTo(132);
        assertThat(withoutItem.equippedItem()).isNull();
        assertThat(movedToBox.location()).isEqualTo(StorageLocation.BOX);
        assertThat(movedToBox.slot()).isEqualTo(2);
        assertThat(movedToBox.id()).isEqualTo(original.id());
        assertThat(movedToBox.species()).isEqualTo(original.species());
        assertThat(movedToBox.individualValues()).isEqualTo(original.individualValues());
        assertThat(movedToBox.effortValues()).isEqualTo(original.effortValues());
        assertThat(movedToBox.captureMetadata()).isEqualTo(original.captureMetadata());
        assertThat(original.moves().moves()).isEmpty();
        assertThat(original.equippedItem()).isNull();
    }

    @Test
    void rejectsNullReplacementMovesAndLocation() {
        Pokemon pokemon = pokemon();
        assertThatThrownBy(() -> pokemon.withMoves(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> pokemon.withLocation(null, 0)).isInstanceOf(NullPointerException.class);
    }

    private Pokemon pokemon() {
        EnumMap<Stat, Integer> baseStats = new EnumMap<>(Stat.class);
        EnumMap<Stat, Integer> zeros = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            baseStats.put(stat, 50);
            zeros.put(stat, 0);
        }
        return new Pokemon(new PokemonId(UUID.randomUUID()),
                new PokemonSpecies(new ExternalResourceId(25), new BaseStats(baseStats)),
                new IndividualValues(zeros), new EffortValues(zeros), Nature.HARDY,
                new Ability(new ExternalResourceId(9)), Gender.MALE, new Shiny(false),
                new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                        new ExternalResourceId(4), LocalDate.of(2026, 11, 28), 5, new ExternalResourceId(1)),
                new MoveSet(Collections.emptyList()), null, StorageLocation.ACTIVE_TEAM, 0);
    }
}
