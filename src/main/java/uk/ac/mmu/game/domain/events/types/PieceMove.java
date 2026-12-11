package uk.ac.mmu.game.domain.events.types;

import uk.ac.mmu.game.domain.util.BoardDimension;
import uk.ac.mmu.game.domain.util.GridPosition;

public record PieceMove(GridPosition oldPos, GridPosition newPos, BoardDimension boardWidth, BoardDimension boardHeight) implements PieceRelatedEvent {}
