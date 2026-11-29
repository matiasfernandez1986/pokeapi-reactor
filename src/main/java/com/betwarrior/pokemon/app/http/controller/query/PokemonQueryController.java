package com.betwarrior.pokemon.app.http.controller.query;

import com.betwarrior.pokemon.app.http.controller.capture.PokemonCaptureResponse;
import com.betwarrior.pokemon.domain.model.PokemonId;
import com.betwarrior.pokemon.domain.usecase.GetBoxUseCase;
import com.betwarrior.pokemon.domain.usecase.GetPokemonDetailUseCase;
import com.betwarrior.pokemon.domain.usecase.GetTeamUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pokemons")
public final class PokemonQueryController {
    private final GetTeamUseCase getTeam;
    private final GetBoxUseCase getBox;
    private final GetPokemonDetailUseCase getDetail;

    public PokemonQueryController(GetTeamUseCase getTeam, GetBoxUseCase getBox, GetPokemonDetailUseCase getDetail) {
        this.getTeam = getTeam;
        this.getBox = getBox;
        this.getDetail = getDetail;
    }

    @GetMapping("/team")
    public Flux<PokemonSummaryResponse> team() {
        return getTeam.get().map(PokemonSummaryResponse::new);
    }

    @GetMapping("/box")
    public Flux<PokemonCaptureResponse> box() {
        return getBox.get().map(PokemonCaptureResponse::new);
    }

    @GetMapping("/{id}")
    public Mono<PokemonDetailResponse> detail(@org.springframework.web.bind.annotation.PathVariable String id) {
        try {
            return getDetail.get(new PokemonId(UUID.fromString(id))).map(PokemonDetailResponse::new);
        } catch (IllegalArgumentException exception) {
            return Mono.error(new org.springframework.web.server.ServerWebInputException("Invalid Pokemon id"));
        }
    }
}
