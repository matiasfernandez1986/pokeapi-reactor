package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.domain.usecase.GetTeamUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ServerWebInputException;
import com.betwarrior.pokemon.domain.model.TrainerId;
import java.util.UUID;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemons")
public final class GetTeamController {
    private final GetTeamUseCase getTeam;

    public GetTeamController(GetTeamUseCase getTeam) {
        this.getTeam = getTeam;
    }

    @GetMapping("/team")
    public Flux<PokemonSummaryResponse> getTeam(@PathVariable String trainerId) {
        try { return getTeam.get(new TrainerId(UUID.fromString(trainerId))).map(PokemonSummaryResponse::new); }
        catch (IllegalArgumentException exception) { throw new ServerWebInputException("Invalid trainer id"); }
    }
}
