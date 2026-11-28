package com.betwarrior.pokemon.app.http.controller.capture;

import com.betwarrior.pokemon.domain.model.capture.Gender;
import com.betwarrior.pokemon.domain.model.genetics.Nature;
import com.betwarrior.pokemon.domain.model.stats.Stat;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

public class PokemonCaptureRequest {
    @Min(1) public int speciesId;
    @Min(1) public int abilityId;
    @NotNull
    public Map<Stat, Integer> individualValues;
    @NotNull
    public Map<Stat, Integer> effortValues;
    @NotNull
    public Nature nature;
    @NotNull
    public Gender gender;
    public boolean shiny;
    @NotBlank @Pattern(regexp = "^[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}$") public String originalTrainerId;
    @Min(1) public int pokeballId;
    @Min(1)
    @Max(100)
    public int initialLevel;
    @Min(1) public int originLocationId;
    @NotNull
    public List<Integer> moveIds;
    @Min(1) public Integer equippedItemId;
}
