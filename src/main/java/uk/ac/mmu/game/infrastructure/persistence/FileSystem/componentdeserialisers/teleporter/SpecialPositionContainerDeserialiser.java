package uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter;

import java.util.List;

import uk.ac.mmu.game.domain.board.specialpositions.SpecialPositionContainer;
import uk.ac.mmu.game.domain.util.BoardDimension;
import uk.ac.mmu.game.domain.util.BoardDimensionInvalidException;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.FileSystemUtil;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.DeserialisedObjectNotCreatedException;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.GameSubcomponentDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.ImplFactoryException;

public class SpecialPositionContainerDeserialiser implements GameSubcomponentDeserialiser<SpecialPositionContainer> {

    private final String BOARD_DIMENSIONS_HEADER;
    private final String SPECIAL_POSITION_CONTAINER_HEADER;

    private boolean boardDimensionsAcquired = false;
    private boolean specialPositionContainerAcquired = false;

    private BoardDimension boardWidth;
    private BoardDimension boardHeight;

    private String specialPositionContainerImpl;

    public SpecialPositionContainerDeserialiser(String boardDimensionsHeader, String specialPositionContainerHeader) {
        this.BOARD_DIMENSIONS_HEADER = boardDimensionsHeader;
        this.SPECIAL_POSITION_CONTAINER_HEADER = specialPositionContainerHeader;
    }

    @Override
    public void loadNextLine(String line) {
        if (this.loadedObjectSuccessfully()) {
            return;
        }

        List<String> linePieces = FileSystemUtil.splitString(line);

        if (linePieces.size() == 3 && !this.boardDimensionsAcquired) {
            if (linePieces.get(0).equals(this.BOARD_DIMENSIONS_HEADER)) {

                int width = FileSystemUtil.stringToUnsignedNonZeroInt(linePieces.get(1));
                int height = FileSystemUtil.stringToUnsignedNonZeroInt(linePieces.get(2));

                if (width <= 0 || height <= 0) {
                    return;
                }

                try {
                    this.boardWidth = BoardDimension.create(width);
                    this.boardHeight = BoardDimension.create(height);
                } catch (BoardDimensionInvalidException ignored) {
                    return;
                }

                this.boardDimensionsAcquired = true;
            }
        } else if (linePieces.size() == 2 && !this.specialPositionContainerAcquired) {
            if (linePieces.get(0).equals(this.SPECIAL_POSITION_CONTAINER_HEADER)) {
                this.specialPositionContainerImpl = linePieces.get(1);

                this.specialPositionContainerAcquired = true;
            }
        }
    }

    @Override
    public boolean loadedObjectSuccessfully() {
        return this.boardDimensionsAcquired && this.specialPositionContainerAcquired;
    }

    @Override
    public SpecialPositionContainer getObject() throws DeserialisedObjectNotCreatedException {
        if (!this.boardDimensionsAcquired) {
            throw new DeserialisedObjectNotCreatedException("SpecialPositionContainer not created successfully, couldn't get board dimensions");
        }

        if (!this.specialPositionContainerAcquired) {
            throw new DeserialisedObjectNotCreatedException("SpecialPositionContainer not created successfully, couldn't get container strategy");
        }

        try {
            return SpecialPositionContainerMapper.getImplementationFromString(
                    this.specialPositionContainerImpl,
                    this.boardWidth,
                    this.boardHeight
            );
        } catch (ImplFactoryException ignored) {
            throw new DeserialisedObjectNotCreatedException("SpecialPositionContainer not created successfully, provided strategy doesn't exist");
        }
    }

}
