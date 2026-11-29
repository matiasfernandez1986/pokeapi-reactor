package com.betwarrior.pokemon.domain.model.moves;

import com.betwarrior.pokemon.domain.model.ExternalResourceId;
import com.betwarrior.pokemon.domain.model.exception.DomainException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MoveSet {
    public static final int MAX_MOVES = 4;

    private final List<ExternalResourceId> moves;

    public MoveSet(List<ExternalResourceId> moves) {
        if (moves == null) {
            throw new DomainException("Moves are required");
        }
        if (moves.size() > MAX_MOVES) {
            throw new DomainException("A Pokemon can have at most " + MAX_MOVES + " moves");
        }

        List<ExternalResourceId> copy = new ArrayList<>();
        for (ExternalResourceId move : moves) copy.add(java.util.Objects.requireNonNull(move, "move id"));
        this.moves = Collections.unmodifiableList(copy);
    }

    public List<ExternalResourceId> moves() {
        return moves;
    }
}
