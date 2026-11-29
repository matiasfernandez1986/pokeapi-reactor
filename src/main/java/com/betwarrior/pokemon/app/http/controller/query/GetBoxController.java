package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.usecase.GetBoxUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/pokemons")
public final class GetBoxController {
    private final GetBoxUseCase getBox;

    public GetBoxController(GetBoxUseCase getBox) {
        this.getBox = getBox;
    }

    @GetMapping("/box")
    public Flux<PokemonCaptureResponse> getBox() {
        return getBox.get().map(PokemonCaptureResponse::new);
    }
}
