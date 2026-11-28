package com.betwarrior.pokemon.domain.service;

import com.betwarrior.pokemon.domain.model.Trainer;
import com.betwarrior.pokemon.domain.model.TrainerId;
import reactor.core.publisher.Mono;

public interface TrainerRepository {
    Mono<Trainer> findById(TrainerId id);
}
