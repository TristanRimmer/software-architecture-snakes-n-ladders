package uk.ac.mmu.game.usecase.subscribers;

import uk.ac.mmu.game.domain.events.PieceRelatedEventSubscriber;
import uk.ac.mmu.game.domain.events.types.PieceMove;
import uk.ac.mmu.game.domain.events.types.PieceRelatedEvent;
import uk.ac.mmu.game.domain.events.types.PieceWon;
import uk.ac.mmu.game.domain.events.types.PiecesHit;
import uk.ac.mmu.game.domain.events.types.SpecialPositionMovedPiece;
import uk.ac.mmu.game.domain.events.types.TemporaryNewPiecePosition;
import uk.ac.mmu.game.domain.pieces.positiontrackers.LowerLeftOrigin;
import uk.ac.mmu.game.domain.util.BoardDimension;
import uk.ac.mmu.game.domain.util.GridPosition;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;

public final class PieceRelatedEventPrinter implements PieceRelatedEventSubscriber {
    private final TextOutputHandler output;
    // The displacement of this type of piece can be recycled as the standard scalar board position
    private final LowerLeftOrigin boardMapper = new LowerLeftOrigin();
    
    public PieceRelatedEventPrinter(TextOutputHandler outputStrategy) {
        this.output = outputStrategy;
    }

    @Override
    public void notify(PieceRelatedEvent event) {
        switch (event) {
            case PieceMove ev -> this.action(ev);
            case PiecesHit ev -> this.action(ev);
            case PieceWon ev -> this.action(ev);
            case SpecialPositionMovedPiece ev-> this.action(ev);
            case TemporaryNewPiecePosition ev -> this.action(ev);
        }
    }

    private void action(PieceMove event) {
        this.output.println(
            "-> piece has moved from " 
            + event.oldPos() + " (" 
            + this.gridPositionToScalarValue(event.oldPos(), event.boardWidth(), event.boardHeight()) 
            +  ") to " + event.newPos() + " (" 
            + this.gridPositionToScalarValue(event.newPos(), event.boardWidth(), event.boardHeight())
            + ")");
    }

    private void action(PiecesHit event) {
        this.output.println("-> piece has hit another piece on the board!");
    }
    private void action(SpecialPositionMovedPiece event) {
        this.output.println("-> piece has landed on a teleporter!");
    }

    private void action(PieceWon event) {
        this.output.println(
            "-> piece has won! It finished at " 
            + event.piece().getCurrentPosition() + " ("
            + this.gridPositionToScalarValue(
                event.piece().getCurrentPosition(), event.width(), event.height())
            + ")!");
    }

    private void action(TemporaryNewPiecePosition event) {
        this.output.println("-> (internally, the piece is at " + event.temp() + ")");
    }

    private int gridPositionToScalarValue(GridPosition pos, BoardDimension width, BoardDimension height) {
        return this.boardMapper.gridPositionToDisplacement(pos, width, height) + 1;
    }
}
