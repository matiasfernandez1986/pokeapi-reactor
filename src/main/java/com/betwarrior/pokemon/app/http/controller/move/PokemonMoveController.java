package com.betwarrior.pokemon.app.http.controller.move;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.usecase.MovePokemonUseCase;
import java.util.UUID;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/pokemons")
public final class PokemonMoveController {
    private final MovePokemonUseCase useCase;

    public PokemonMoveController(MovePokemonUseCase useCase) {
        this.useCase = useCase;
    }

    @PatchMapping("/{id}/location")
    public Mono<PokemonCaptureResponse> move(@PathVariable String id,
            @Valid @RequestBody MovePokemonRequest request) {
        final PokemonId pokemonId;
        try {
            pokemonId = new PokemonId(UUID.fromString(id));
        } catch (IllegalArgumentException exception) {
            return Mono.error(new ServerWebInputException("Invalid Pokemon id"));
        }
        return useCase.move(pokemonId, request.getLocation()).map(PokemonCaptureResponse::new);
    }
}
