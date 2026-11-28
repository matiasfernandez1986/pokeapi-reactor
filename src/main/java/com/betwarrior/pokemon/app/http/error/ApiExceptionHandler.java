package com.betwarrior.pokemon.app.http.error;

import com.betwarrior.pokemon.domain.model.exception.DomainException;
import com.betwarrior.pokemon.domain.model.exception.PokemonNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(PokemonNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Mono<Map<String, String>> notFound(PokemonNotFoundException e) {
        return Mono.just(java.util.Collections.singletonMap("error", e.getMessage()));
    }

    @ExceptionHandler({WebExchangeBindException.class, ServerWebInputException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Mono<Map<String, String>> invalidRequest(Exception e) {
        return Mono.just(java.util.Collections.singletonMap("error", "Invalid request"));
    }

    @ExceptionHandler(DomainException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Mono<Map<String, String>> domain(DomainException e) {
        return Mono.just(java.util.Collections.singletonMap("error", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public Mono<Map<String, String>> external(Exception e) {
        return Mono.just(java.util.Collections.singletonMap("error", "External service failure"));
    }
}
