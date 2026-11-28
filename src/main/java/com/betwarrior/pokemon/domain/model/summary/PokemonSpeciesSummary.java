package com.betwarrior.pokemon.domain.model.summary;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.stats.BaseStats;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Read-only catalogue data used to present a Pokemon. */
public final class PokemonSpeciesSummary {
    private final ExternalResourceId id;
    private final String name;
    private final List<String> types;
    private final BaseStats baseStats;
    private final String frontDefaultSprite;

    public PokemonSpeciesSummary(ExternalResourceId id, String name, List<String> types,
            BaseStats baseStats, String frontDefaultSprite) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.types = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(types, "types")));
        this.baseStats = Objects.requireNonNull(baseStats, "baseStats");
        this.frontDefaultSprite = frontDefaultSprite;
    }
    public ExternalResourceId id() { return id; }
    public String name() { return name; }
    public List<String> types() { return types; }
    public BaseStats baseStats() { return baseStats; }
    public String frontDefaultSprite() { return frontDefaultSprite; }
}
