package com.betwarrior.pokemon.domain.model;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdentityValuesTest {
    @Test
    void pokemonIdComparesByUuidValue() {
        UUID value = UUID.fromString("33333333-3333-4333-8333-333333333333");
        PokemonId first = new PokemonId(value);
        PokemonId same = new PokemonId(value);
        assertThat(first.value()).isEqualTo(value);
        assertThat(first).isEqualTo(same);
        assertThat(first.hashCode()).isEqualTo(same.hashCode());
        assertThat(first).isNotEqualTo(new Object());
    }

    @Test
    void externalResourceIdRequiresPositiveNumericValueAndComparesByValue() {
        ExternalResourceId first = new ExternalResourceId(25);
        ExternalResourceId same = new ExternalResourceId(25);

        assertThat(first.value()).isEqualTo(25);
        assertThat(first).isEqualTo(same);
        assertThat(first.hashCode()).isEqualTo(same.hashCode());
        assertThat(first.toString()).isEqualTo("25");
        assertThatThrownBy(() -> new ExternalResourceId(0)).isInstanceOf(DomainException.class);
    }

    @Test
    void trainerIdComparesByApplicationUuid() {
        UUID value = UUID.fromString("11111111-1111-4111-8111-111111111111");
        TrainerId first = new TrainerId(value);

        assertThat(first.value()).isEqualTo(value);
        assertThat(first).isEqualTo(new TrainerId(value));
        assertThat(first.hashCode()).isEqualTo(new TrainerId(value).hashCode());
    }

    @Test
    void trainerRequiresAnIdAndNonBlankName() {
        Trainer trainer = new Trainer(new TrainerId(UUID.fromString("11111111-1111-4111-8111-111111111111")), " Ash ");
        assertThat(trainer.name()).isEqualTo("Ash");
        assertThatThrownBy(() -> new Trainer(trainer.id(), " ")).isInstanceOf(DomainException.class);
    }

    @Test
    void storageCapacityCannotBeInstantiated() throws Exception {
        java.lang.reflect.Constructor<com.betwarrior.pokemon.domain.model.storage.StorageCapacity> constructor =
                com.betwarrior.pokemon.domain.model.storage.StorageCapacity.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertThatThrownBy(constructor::newInstance)
                .hasCauseInstanceOf(AssertionError.class);
    }
}
