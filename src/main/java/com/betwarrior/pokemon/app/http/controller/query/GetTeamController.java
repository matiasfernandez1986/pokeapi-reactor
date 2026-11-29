package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.usecase.GetTeamUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/pokemons")
public final class GetTeamController {
    private final GetTeamUseCase getTeam;

    public GetTeamController(GetTeamUseCase getTeam) {
        this.getTeam = getTeam;
    }

    @GetMapping("/team")
    public Flux<PokemonSummaryResponse> getTeam() {
        return getTeam.get().map(PokemonSummaryResponse::new);
    }
}
