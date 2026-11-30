package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.usecase.GetBoxUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Flux;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemons")
public final class GetBoxController {
    private final GetBoxUseCase getBox;

    public GetBoxController(GetBoxUseCase getBox) {
        this.getBox = getBox;
    }

    @GetMapping("/box")
    public Flux<PokemonCaptureResponse> getBox(@PathVariable String trainerId) {
        try {
            return getBox.get(new TrainerId(UUID.fromString(trainerId))).map(PokemonCaptureResponse::new);
        } catch (IllegalArgumentException exception) {
            throw new ServerWebInputException("Invalid trainer id");
        }
    }
}
