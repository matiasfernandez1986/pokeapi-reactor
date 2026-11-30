package com.betwarrior.pokemon.app.http.controller.capture;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.TrainerId;
import com.betwarrior.pokemon.domain.model.storage.EquippedItem;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase;
import com.betwarrior.pokemon.domain.usecase.CapturePokemonUseCase.CapturePokemonCommand;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemons")
public class PokemonCaptureController {
    private final CapturePokemonUseCase useCase;

    public PokemonCaptureController(CapturePokemonUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    public Mono<ResponseEntity<PokemonCaptureResponse>> capture(
            @PathVariable String trainerId,
            @javax.validation.Valid @RequestBody PokemonCaptureRequest request) {
        final TrainerId owner;
        try { owner = new TrainerId(UUID.fromString(trainerId)); }
        catch (IllegalArgumentException exception) { return Mono.error(new org.springframework.web.server.ServerWebInputException("Invalid trainer id")); }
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
        return useCase.capture(command, owner)
                .map(pokemon -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(new PokemonCaptureResponse(pokemon)));
    }
}
