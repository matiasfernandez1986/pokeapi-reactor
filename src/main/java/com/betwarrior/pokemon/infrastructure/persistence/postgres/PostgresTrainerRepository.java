package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import com.betwarrior.pokemon.domain.model.Trainer;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.service.TrainerRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

public final class PostgresTrainerRepository implements TrainerRepository {
    private final DatabaseClient client;

    public PostgresTrainerRepository(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Trainer> findById(TrainerId id) {
        return client.sql("SELECT id, name FROM trainer WHERE id = :id")
                .bind("id", id.value())
                .map((row, metadata) -> new Trainer(
                        new TrainerId(row.get("id", java.util.UUID.class)), row.get("name", String.class)))
                .one();
    }
}
