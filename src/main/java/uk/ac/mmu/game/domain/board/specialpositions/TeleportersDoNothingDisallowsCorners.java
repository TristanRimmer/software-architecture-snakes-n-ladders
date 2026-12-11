package uk.ac.mmu.game.domain.board.specialpositions;

import java.util.ArrayList;
import java.util.List;

import uk.ac.mmu.game.domain.pieces.Piece;
import uk.ac.mmu.game.domain.util.BoardDimension;
import uk.ac.mmu.game.domain.util.GridPosition;

public final class TeleportersDoNothingDisallowsCorners implements SpecialPositionContainer {

    private final BoardDimension boardWidth;
    private final BoardDimension boardHeight;
    private final List<SpecialLinkedPositions> teleporterList;

    public TeleportersDoNothingDisallowsCorners(BoardDimension boardWidth, BoardDimension boardHeight) {
        this.boardWidth = boardWidth;
        this.boardHeight = boardHeight;
        this.teleporterList = new ArrayList<>();
    }

    @Override
    public SpecialPositionStatus evaluatePieceHittingSpecialPositions(Piece piece) {
        return SpecialPositionStatus.NOTHING_HAPPENED;
    }

    @Override
    public SpecialPositionContainer.TeleporterRegisterStatus registerNewSpecialPosition(SpecialLinkedPositions newPosition) {
        List<GridPosition> relevantPositions = newPosition.getEntryPoints();

        boolean anyPosOnCorner = relevantPositions
                .stream()
                .map(pos -> this.positionLandsOnWinSpot(pos))
                .reduce(false, (a, b) -> a || b);

        if (anyPosOnCorner) {
            return TeleporterRegisterStatus.REJECTED;
        }

        this.teleporterList.add(newPosition);

        return TeleporterRegisterStatus.ACCEPTED;
    }

    @Override
    public List<SpecialLinkedPositions> getSpecialPositions() {
        return this.teleporterList;
    }

    // A special position cannot have a teleporer straight to a winning spot 
    private boolean positionLandsOnWinSpot(GridPosition pos) {
        GridPosition bottomLeft = new GridPosition(0, 0);
        GridPosition topLeft = new GridPosition(0, this.boardWidth.getValue() - 1);
        GridPosition bottomRight = new GridPosition(this.boardWidth.getValue() - 1, 0);
        GridPosition topRight = new GridPosition(this.boardWidth.getValue() - 1, this.boardHeight.getValue() - 1);

        return pos.equals(bottomLeft) || pos.equals(topLeft) || pos.equals(bottomRight) || pos.equals(topRight);
    }
}
