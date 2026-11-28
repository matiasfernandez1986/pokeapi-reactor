package com.betwarrior.pokemon.domain.model.moves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.betwarrior.pokemon.domain.model.exception.DomainException;

public final class MoveSet {
    public static final int MAX_MOVES = 4;

    private final List<String> moves;

    public MoveSet(List<String> moves) {
        if (moves == null) {
            throw new DomainException("Moves are required");
        }
        if (moves.size() > MAX_MOVES) {
            throw new DomainException("A Pokemon can have at most " + MAX_MOVES + " moves");
        }

        List<String> copy = new ArrayList<>();
        for (String move : moves) {
            if (move == null || move.trim().isEmpty()) {
                throw new DomainException("Move name is required");
            }
            copy.add(move.trim());
        }
        this.moves = Collections.unmodifiableList(copy);
    }

    public List<String> moves() {
        return moves;
    }
}
