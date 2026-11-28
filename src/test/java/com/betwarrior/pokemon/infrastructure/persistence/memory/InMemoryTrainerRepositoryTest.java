package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.TrainerId;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTrainerRepositoryTest {
    @Test
    void findsSeededAshAndMistyButReturnsEmptyForUnknownTrainer() {
        InMemoryTrainerRepository repository = new InMemoryTrainerRepository();

        StepVerifier.create(repository.findById(new TrainerId(InMemoryTrainerRepository.ASH_ID)))
                .assertNext(trainer -> assertThat(trainer.name()).isEqualTo("Ash"))
                .verifyComplete();
        StepVerifier.create(repository.findById(new TrainerId(InMemoryTrainerRepository.MISTY_ID)))
                .assertNext(trainer -> assertThat(trainer.name()).isEqualTo("Misty"))
                .verifyComplete();
        StepVerifier.create(repository.findById(new TrainerId(java.util.UUID.randomUUID())))
                .verifyComplete();
    }
}
