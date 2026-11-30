package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.usecase.GetPokemonDetailUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.UUID;
import com.betwarrior.pokemon.domain.model.TrainerId;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemons")
public final class GetPokemonDetailController {
    private final GetPokemonDetailUseCase getPokemonDetail;

    public GetPokemonDetailController(GetPokemonDetailUseCase getPokemonDetail) {
        this.getPokemonDetail = getPokemonDetail;
    }

    @GetMapping("/{id}")
    public Mono<PokemonDetailResponse> getPokemonDetail(@PathVariable String trainerId, @PathVariable String id) {
        try {
            return getPokemonDetail.get(new PokemonId(UUID.fromString(id)), new TrainerId(UUID.fromString(trainerId))).map(PokemonDetailResponse::new);
        } catch (IllegalArgumentException exception) {
            return Mono.error(new ServerWebInputException("Invalid Pokemon or trainer id"));
        }
    }
}
