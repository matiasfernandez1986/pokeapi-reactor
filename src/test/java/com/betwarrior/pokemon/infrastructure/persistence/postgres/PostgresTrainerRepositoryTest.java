package com.betwarrior.pokemon.infrastructure.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.betwarrior.pokemon.domain.model.Trainer;
import com.betwarrior.pokemon.domain.model.TrainerId;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import java.util.UUID;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.RowsFetchSpec;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PostgresTrainerRepositoryTest {
    @Test
    void givenTrainerIdWhenQueriedThenMapsTheStoredTrainer() {
        UUID trainerUuid = UUID.fromString("11111111-1111-4111-8111-111111111111");
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        RowsFetchSpec<Trainer> rows = mock(RowsFetchSpec.class);
        when(client.sql(org.mockito.ArgumentMatchers.contains("FROM trainer WHERE id"))).thenReturn(statement);
        when(statement.bind("id", trainerUuid)).thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Trainer>>any())).thenReturn(rows);
        when(rows.one()).thenReturn(Mono.just(new Trainer(new TrainerId(trainerUuid), "Ash")));

        StepVerifier.create(new PostgresTrainerRepository(client).findById(new TrainerId(trainerUuid)))
                .assertNext(trainer -> {
                    assertThat(trainer.id().value()).isEqualTo(trainerUuid);
                    assertThat(trainer.name()).isEqualTo("Ash");
                }).verifyComplete();

        org.mockito.ArgumentCaptor<BiFunction<Row, RowMetadata, Trainer>> mapper =
                org.mockito.ArgumentCaptor.forClass(BiFunction.class);
        verify(statement).map(mapper.capture());
        Row row = mock(Row.class);
        when(row.get("id", UUID.class)).thenReturn(trainerUuid);
        when(row.get("name", String.class)).thenReturn("Ash");
        Trainer mapped = mapper.getValue().apply(row, mock(RowMetadata.class));
        assertThat(mapped.id()).isEqualTo(new TrainerId(trainerUuid));
        assertThat(mapped.name()).isEqualTo("Ash");
    }

    @Test
    void givenUnknownTrainerIdWhenQueriedThenReturnsEmpty() {
        DatabaseClient client = mock(DatabaseClient.class);
        DatabaseClient.GenericExecuteSpec statement = mock(DatabaseClient.GenericExecuteSpec.class);
        RowsFetchSpec<Trainer> rows = mock(RowsFetchSpec.class);
        when(client.sql(org.mockito.ArgumentMatchers.anyString())).thenReturn(statement);
        when(statement.bind(org.mockito.ArgumentMatchers.eq("id"), org.mockito.ArgumentMatchers.any(UUID.class)))
                .thenReturn(statement);
        when(statement.map(org.mockito.ArgumentMatchers.<BiFunction<Row, RowMetadata, Trainer>>any())).thenReturn(rows);
        when(rows.one()).thenReturn(Mono.empty());

        StepVerifier.create(new PostgresTrainerRepository(client).findById(new TrainerId(UUID.randomUUID())))
                .verifyComplete();
    }
}
