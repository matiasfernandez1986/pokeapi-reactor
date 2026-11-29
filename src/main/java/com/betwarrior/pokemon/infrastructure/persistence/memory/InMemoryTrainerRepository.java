package com.betwarrior.pokemon.infrastructure.persistence.memory;

import com.betwarrior.pokemon.domain.model.Trainer;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.service.TrainerRepository;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryTrainerRepository implements TrainerRepository {
    public static final UUID ASH_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    public static final UUID MISTY_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private final Map<UUID, Trainer> trainers = new ConcurrentHashMap<>();

    public InMemoryTrainerRepository() {
        Arrays.asList(new Trainer(new TrainerId(ASH_ID), "Ash"),
                        new Trainer(new TrainerId(MISTY_ID), "Misty"))
                .forEach(trainer -> trainers.put(trainer.id().value(), trainer));
    }

    @Override
    public Mono<Trainer> findById(TrainerId id) {
        return Mono.justOrEmpty(trainers.get(id.value()));
    }
}
