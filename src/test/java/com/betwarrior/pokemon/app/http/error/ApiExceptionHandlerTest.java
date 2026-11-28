package com.betwarrior.pokemon.app.http.error;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ServerWebInputException;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsInvalidRequestsAndDomainErrorsToClientErrors() {
        StepVerifier.create(handler.invalidRequest(new ServerWebInputException("bad payload")))
                .assertNext(body -> assertThat(body).containsEntry("error", "Invalid request"))
                .verifyComplete();
        StepVerifier.create(handler.domain(new DomainException("Unknown trainer id")))
                .assertNext(body -> assertThat(body).containsEntry("error", "Unknown trainer id"))
                .verifyComplete();
    }

    @Test
    void mapsUnexpectedFailuresToExternalServiceResponse() {
        StepVerifier.create(handler.external(new IllegalStateException("upstream failure")))
                .assertNext(body -> assertThat(body).containsEntry("error", "External service failure"))
                .verifyComplete();
    }
}
