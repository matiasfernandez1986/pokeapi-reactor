package com.betwarrior.pokemon.domain.service;

import java.util.function.Function;
import reactor.core.publisher.Mono;

/** Executes a storage change against one consistent view, committing only on success. */
public interface StorageUnitOfWork {
    <T> Mono<T> execute(Function<StorageSession, Mono<T>> operation);
}
