package com.betwarrior.pokemon.app.http.controller.move;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.usecase.MovePokemonUseCase;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import javax.validation.Valid;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemons")
public final class PokemonMoveController {
    private final MovePokemonUseCase useCase;

    public PokemonMoveController(MovePokemonUseCase useCase) {
        this.useCase = useCase;
    }

    @PatchMapping("/{id}/location")
    public Mono<PokemonCaptureResponse> move(@PathVariable String trainerId,
                                             @PathVariable String id,
                                             @Valid @RequestBody MovePokemonRequest request) {
        final PokemonId pokemonId;
        try {
            pokemonId = new PokemonId(UUID.fromString(id));
        } catch (IllegalArgumentException exception) {
            return Mono.error(new ServerWebInputException("Invalid Pokemon id"));
        }
        try {
            return useCase.move(pokemonId, request.getLocation(), new TrainerId(UUID.fromString(trainerId))).map(PokemonCaptureResponse::new);
        } catch (IllegalArgumentException exception) {
            return Mono.error(new ServerWebInputException("Invalid trainer id"));
        }
    }
}
