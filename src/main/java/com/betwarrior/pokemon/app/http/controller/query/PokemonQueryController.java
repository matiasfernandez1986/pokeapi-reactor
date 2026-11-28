package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.usecase.GetBoxUseCase;
import com.betwarrior.pokemon.domain.usecase.GetTeamUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/pokemons")
public final class PokemonQueryController {
    private final GetTeamUseCase getTeam;
    private final GetBoxUseCase getBox;
    public PokemonQueryController(GetTeamUseCase getTeam, GetBoxUseCase getBox) { this.getTeam = getTeam; this.getBox = getBox; }
    @GetMapping("/team")
    public Flux<PokemonSummaryResponse> team() { return getTeam.get().map(PokemonSummaryResponse::new); }
    @GetMapping("/box")
    public Flux<PokemonCaptureResponse> box() { return getBox.get().map(PokemonCaptureResponse::new); }
}
