package com.betwarrior.pokemon.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.betwarrior.pokemon.domain.model.Pokemon;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.capture.CaptureMetadata;
import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.genetics.EffortValues;
import com.betwarrior.pokemon.domain.model.genetics.IndividualValues;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.moves.MoveSet;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import com.betwarrior.pokemon.domain.model.stats.Stat;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.storage.StorageCapacity;
import com.betwarrior.pokemon.domain.model.storage.StorageLocation;

class PokemonDomainServiceTest {
    private static final LocalDate CAPTURE_DATE = LocalDate.of(2020, 1, 1);
    private static final UUID POKEMON_ID_VALUE =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final int MAXED_STATS_IN_EFFORT_FIXTURE = 2;

    private final PokemonDomainService service = new PokemonDomainService();

    private Map<Stat, Integer> values(int value) {
        Map<Stat, Integer> result = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            result.put(stat, value);
        }
        return result;
    }

    private Map<Stat, Integer> validEffortValues() {
        Map<Stat, Integer> effortValues = values(EffortValues.MIN_VALUE);
        effortValues.put(Stat.HP, EffortValues.MAX_PER_STAT);
        effortValues.put(Stat.ATTACK, EffortValues.MAX_PER_STAT);
        effortValues.put(
                Stat.DEFENSE,
                EffortValues.MAX_TOTAL - (MAXED_STATS_IN_EFFORT_FIXTURE * EffortValues.MAX_PER_STAT));
        return effortValues;
    }

    private Pokemon assemble(
            PokemonId id,
            Map<Stat, Integer> baseStats,
            Map<Stat, Integer> individualValues,
            Map<Stat, Integer> effortValues,
            Nature nature,
            int abilityId,
            Gender gender,
            boolean shiny,
            List<ExternalResourceId> moves,
            EquippedItem equippedItem,
            StorageLocation location,
            int slot) {
        return service.assemble(
                id,
                25,
                baseStats,
                individualValues,
                effortValues,
                nature,
                abilityId,
                gender,
                shiny,
                captureMetadata(CaptureMetadata.MIN_LEVEL),
                moves,
                equippedItem,
                location,
                slot);
    }

    private CaptureMetadata captureMetadata(int initialLevel) {
        return new CaptureMetadata(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")),
                new ExternalResourceId(4), CAPTURE_DATE, initialLevel, new ExternalResourceId(1));
    }

    private PokemonId pokemonId() {
        return new PokemonId(POKEMON_ID_VALUE);
    }

    @Test
    void assemblesConsistentPokemonWithProvidedIdAndDetails() {
        // given
        PokemonId expectedId = pokemonId();
        List<ExternalResourceId> expectedMoves = Arrays.asList(new ExternalResourceId(85),
                new ExternalResourceId(98), new ExternalResourceId(231), new ExternalResourceId(182));

        // when
        Pokemon pokemon = assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MAX_VALUE),
                validEffortValues(),
                Nature.JOLLY,
                9,
                Gender.MALE,
                true,
                expectedMoves,
                new EquippedItem(new ExternalResourceId(132)),
                StorageLocation.ACTIVE_TEAM,
                StorageLocation.ACTIVE_TEAM.capacity() - 1);

        // then
        assertThat(pokemon.id()).isEqualTo(expectedId);
        assertThat(pokemon.id().value()).isEqualTo(POKEMON_ID_VALUE);
        assertThat(pokemon.species().id().value()).isEqualTo(25);
        assertThat(pokemon.species().baseStats().get(Stat.HP)).isEqualTo(1);
        assertThat(pokemon.ability().id().value()).isEqualTo(9);
        assertThat(pokemon.individualValues().get(Stat.SPEED))
                .isEqualTo(IndividualValues.MAX_VALUE);
        assertThat(pokemon.individualValues().total()).isEqualTo(186);
        assertThat(pokemon.effortValues().total()).isEqualTo(510);
        assertThat(pokemon.nature().modifierFor(Stat.SPEED)).isEqualTo(1.1d);
        assertThat(pokemon.nature().modifierFor(Stat.SPECIAL_ATTACK)).isEqualTo(0.9d);
        assertThat(pokemon.gender()).isEqualTo(Gender.MALE);
        assertThat(pokemon.shiny().isShiny()).isTrue();
        assertThat(pokemon.moves().moves()).containsExactlyElementsOf(expectedMoves);
        assertThat(pokemon.moves().moves()).hasSize(4);
        assertThat(pokemon.equippedItem().id().value()).isEqualTo(132);
        assertThat(pokemon.location()).isEqualTo(StorageLocation.ACTIVE_TEAM);
        assertThat(pokemon.slot()).isEqualTo(StorageLocation.ACTIVE_TEAM.capacity() - 1);
    }

    @Test
    void acceptsBoundaryValuesNeutralNatureAndEmptyMovesInBox() {
        // given
        PokemonId expectedId = pokemonId();
        List<ExternalResourceId> noMoves = Collections.emptyList();
        CaptureMetadata maximumLevelCapture = captureMetadata(CaptureMetadata.MAX_LEVEL);

        // when
        Pokemon pokemon = assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                validEffortValues(),
                Nature.HARDY,
                9,
                Gender.GENDERLESS,
                false,
                noMoves,
                null,
                StorageLocation.BOX,
                StorageLocation.BOX.capacity() - 1);

        // then
        assertThat(BaseStats.MIN_VALUE).isEqualTo(1);
        assertThat(IndividualValues.MIN_VALUE).isZero();
        assertThat(IndividualValues.MAX_VALUE).isEqualTo(31);
        assertThat(IndividualValues.MAX_TOTAL).isEqualTo(186);
        assertThat(EffortValues.MAX_PER_STAT).isEqualTo(252);
        assertThat(EffortValues.MAX_TOTAL).isEqualTo(510);
        assertThat(MoveSet.MAX_MOVES).isEqualTo(4);
        assertThat(StorageCapacity.FIRST_SLOT).isZero();
        assertThat(StorageLocation.ACTIVE_TEAM.capacity()).isEqualTo(6);
        assertThat(StorageLocation.BOX.capacity()).isEqualTo(30);
        assertThat(CaptureMetadata.MIN_LEVEL).isEqualTo(1);
        assertThat(CaptureMetadata.MAX_LEVEL).isEqualTo(100);
        assertThat(maximumLevelCapture.initialLevel()).isEqualTo(100);
        assertThat(Nature.values()).hasSize(25);
        assertThat(pokemon.nature().isNeutral()).isTrue();
        assertThat(pokemon.nature().modifierFor(Stat.HP)).isEqualTo(1.0d);
        assertThat(pokemon.individualValues().get(Stat.HP))
                .isEqualTo(IndividualValues.MIN_VALUE);
        assertThat(pokemon.moves().moves()).isEmpty();
        assertThat(pokemon.equippedItem()).isNull();
        assertThat(pokemon.slot()).isEqualTo(StorageLocation.BOX.capacity() - 1);
    }

    @Test
    void rejectsInvalidStatsGeneticsAndStorageSlots() {
        // given
        Map<Stat, Integer> invalidBaseStats = values(BaseStats.MIN_VALUE);
        invalidBaseStats.put(Stat.HP, BaseStats.MIN_VALUE - 1);
        Map<Stat, Integer> invalidIndividualValues = values(IndividualValues.MIN_VALUE);
        invalidIndividualValues.put(Stat.SPEED, IndividualValues.MAX_VALUE + 1);
        Map<Stat, Integer> invalidPerStatEffortValues =
                values(EffortValues.MIN_VALUE);
        invalidPerStatEffortValues.put(Stat.HP, EffortValues.MAX_PER_STAT + 1);
        Map<Stat, Integer> invalidTotalEffortValues =
                values(EffortValues.MIN_VALUE);
        invalidTotalEffortValues.put(Stat.HP, EffortValues.MAX_PER_STAT);
        invalidTotalEffortValues.put(Stat.ATTACK, EffortValues.MAX_PER_STAT);
        invalidTotalEffortValues.put(
                Stat.DEFENSE,
                EffortValues.MAX_TOTAL + 1 - (MAXED_STATS_IN_EFFORT_FIXTURE * EffortValues.MAX_PER_STAT));
        PokemonId expectedId = pokemonId();

        // when
        Throwable baseStatsException = catchThrowable(() -> assemble(
                expectedId,
                invalidBaseStats,
                values(IndividualValues.MIN_VALUE),
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable individualValuesException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                invalidIndividualValues,
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable perStatEffortValuesException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                invalidPerStatEffortValues,
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable totalEffortValuesException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                invalidTotalEffortValues,
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable activeTeamSlotException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.ACTIVE_TEAM,
                StorageLocation.ACTIVE_TEAM.capacity()));
        Throwable boxSlotException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageLocation.BOX.capacity()));

        // then
        assertThat(baseStatsException).isInstanceOf(DomainException.class);
        assertThat(individualValuesException).isInstanceOf(DomainException.class);
        assertThat(perStatEffortValuesException).isInstanceOf(DomainException.class);
        assertThat(totalEffortValuesException).isInstanceOf(DomainException.class);
        assertThat(activeTeamSlotException).isInstanceOf(DomainException.class);
        assertThat(boxSlotException).isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsMissingAbilityTooManyMovesAndCaptureLevelOutsideRange() {
        // given
        PokemonId expectedId = pokemonId();
        List<ExternalResourceId> tooManyMoves = Arrays.asList(
                new ExternalResourceId(1), new ExternalResourceId(2), new ExternalResourceId(3),
                new ExternalResourceId(4), new ExternalResourceId(5));

        // when
        Throwable missingAbilityException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                0,
                Gender.MALE,
                false,
                Collections.<ExternalResourceId>emptyList(),
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable tooManyMovesException = catchThrowable(() -> assemble(
                expectedId,
                values(BaseStats.MIN_VALUE),
                values(IndividualValues.MIN_VALUE),
                values(EffortValues.MIN_VALUE),
                Nature.HARDY,
                9,
                Gender.MALE,
                false,
                tooManyMoves,
                null,
                StorageLocation.BOX,
                StorageCapacity.FIRST_SLOT));
        Throwable invalidCaptureLevelException = catchThrowable(
                () -> captureMetadata(CaptureMetadata.MAX_LEVEL + 1));

        // then
        assertThat(missingAbilityException).isInstanceOf(DomainException.class);
        assertThat(tooManyMovesException).isInstanceOf(DomainException.class);
        assertThat(invalidCaptureLevelException).isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsNullMoveSet() {
        Throwable error = catchThrowable(() -> new MoveSet(null));
        assertThat(error).isInstanceOf(DomainException.class).hasMessage("Moves are required");
    }
}
