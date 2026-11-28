package com.betwarrior.pokemon.app.http.controller.capture;

import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase.CapturePokemonCommand;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/pokemons")
public class PokemonCaptureController {
    private final CapturePokemonUseCase useCase;

    public PokemonCaptureController(CapturePokemonUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    public Mono<ResponseEntity<PokemonCaptureResponse>> capture(
            @javax.validation.Valid @RequestBody PokemonCaptureRequest request) {
        CapturePokemonCommand command = new CapturePokemonCommand(
                request.speciesId,
                request.abilityId,
                request.individualValues,
                request.effortValues,
                request.nature,
                request.gender,
                request.shiny,
                request.originalTrainerId,
                request.pokeballId,
                request.initialLevel,
                request.originLocationId,
                request.moveIds,
                request.equippedItemId == null ? null : new EquippedItem(new ExternalResourceId(request.equippedItemId)));
        return useCase.capture(command)
                .map(pokemon -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(new PokemonCaptureResponse(pokemon)));
    }
}
