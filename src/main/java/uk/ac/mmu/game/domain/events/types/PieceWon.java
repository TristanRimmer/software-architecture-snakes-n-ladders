package uk.ac.mmu.game.domain.events.types;

import uk.ac.mmu.game.domain.pieces.Piece;
import uk.ac.mmu.game.domain.util.BoardDimension;

public record PieceWon(Piece piece, int pieceNum, BoardDimension width, BoardDimension height) implements PieceRelatedEvent {}