package uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter;

import uk.ac.mmu.game.domain.board.specialpositions.SpecialPositionContainer;
import uk.ac.mmu.game.domain.board.specialpositions.TeleporterContainerDisallowingWinTeleporters;
import uk.ac.mmu.game.domain.board.specialpositions.TeleportersDoNothingDisallowsCorners;
import uk.ac.mmu.game.domain.util.BoardDimension;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.ImplFactoryException;

public class SpecialPositionContainerMapper {

    public static final String NULL_TELEPORTER_RULE = "TeleportersDoNothing";
    public static final String TELEPORTERS_WORK = "TeleportersWork";

    public static SpecialPositionContainer getImplementationFromString(String name, BoardDimension boardWidth, BoardDimension boardHeight) throws ImplFactoryException {
        return switch (name) {
            case NULL_TELEPORTER_RULE ->
                new TeleportersDoNothingDisallowsCorners(boardWidth, boardHeight);
            case TELEPORTERS_WORK ->
                new TeleporterContainerDisallowingWinTeleporters(boardWidth, boardHeight);
            default ->
                throw new ImplFactoryException("Invalid option provided to Special Position Container Factory");
        };
    }

    public static String getStringFromImplemention(SpecialPositionContainer impl) {
        return switch (impl) {
            case TeleporterContainerDisallowingWinTeleporters ignored ->
                TELEPORTERS_WORK;
            case TeleportersDoNothingDisallowsCorners ignored ->
                NULL_TELEPORTER_RULE;
        };
    }
}
