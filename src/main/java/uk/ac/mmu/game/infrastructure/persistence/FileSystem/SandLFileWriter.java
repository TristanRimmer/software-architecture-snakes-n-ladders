package uk.ac.mmu.game.infrastructure.persistence.FileSystem;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import uk.ac.mmu.game.domain.board.Board;
import uk.ac.mmu.game.domain.board.specialpositions.SpecialLinkedPositions;
import uk.ac.mmu.game.domain.board.specialpositions.SpecialPositionContainer;
import uk.ac.mmu.game.domain.game.gameturn.GameTurn;
import uk.ac.mmu.game.domain.pieces.positiontrackers.PositionTrackingConverter;
import uk.ac.mmu.game.domain.rules.hitcondition.CollisionCondition;
import uk.ac.mmu.game.domain.rules.wincondition.WinCondition;
import uk.ac.mmu.game.domain.util.GridPosition;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.generaterandomnumber.GenerateRandomNumberMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.hitcondition.HitConditionMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.positiontrackingconverter.PositionTrackingConverterMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionContainerMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.turnsequence.GameTurnMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.wincondition.WinConditionMapper;

public class SandLFileWriter {

    private enum SandLFileWriterFailures {
        MISSING_BOARD,
        MISSING_TELEPORTERS,
        MISSING_HIT_CONDITION,
        MISSING_WIN_CONDITION,
        MISSING_TURN_SEQUENCE,
        MISSING_DICE_ROLLS,
        MISSING_PIECE_CONFIG,
        FILE_WRITER_FAILURE
    };

    public class SandLFileWriterException extends Exception {

        public SandLFileWriterException(SandLFileWriterFailures failure) {
            super(switch (failure) {
                case FILE_WRITER_FAILURE ->
                    "File Writer failed and it was not your fault.";
                // These are all backend errors, ie the builder wasnt complete 
                case MISSING_BOARD ->
                    "Missing Board Config";
                case MISSING_DICE_ROLLS ->
                    "Missing Dice Rolls";
                case MISSING_HIT_CONDITION ->
                    "Missing Collision Condition";
                case MISSING_PIECE_CONFIG ->
                    "Missing Piece Config";
                case MISSING_TELEPORTERS ->
                    "Missing Teleporter Config";
                case MISSING_TURN_SEQUENCE ->
                    "Missing turn sequence";
                case MISSING_WIN_CONDITION ->
                    "Missing win condition";
            });
        }
    }

    private boolean haveBoardValues = false;
    private boolean haveTeleporters = false;
    private boolean haveHitRule = false;
    private boolean haveWinRule = false;
    private boolean haveTurnSequence = false;
    private boolean haveDiceRolls = false;
    private boolean havePieceConfig = false;

    public static final String SAVE_FILE_CUSTOM_EXTENSION = ".sandl";

    private final Path storageDirectory;
    private final List<String> lines;

    public SandLFileWriter(Path storageDirectory) {
        this.storageDirectory = storageDirectory;
        this.lines = new ArrayList<>();

        this.lines.add(SavedGameHeaders.GAME_SAVE_FILE_HEADER.value());
    }

    public SandLFileWriter addBoardProperties(Board board) {
        this.lines.add(
                SavedGameHeaders.BOARD_SIZE_HEADER.value()
                + " " + board.getBoardWidth().getValue()
                + " " + board.getBoardHeight().getValue()
        );

        this.haveBoardValues = true;
        return this;
    }

    public SandLFileWriter addTeleporterProperties(SpecialPositionContainer container) {
        this.lines.add(SavedGameHeaders.SPECIAL_POSITION_HEADER.value() + " " + container.getSpecialPositions().size());

        for (SpecialLinkedPositions pos : container.getSpecialPositions()) {
            String string = SpecialPositionMapper.getStringFromImplemention(pos);

            for (GridPosition currPos : pos.getListOfSpecialPositions()) {
                string = string + " " + currPos.x() + " " + currPos.y();
            }

            this.lines.add(string);
        }
        String containerImpl = SpecialPositionContainerMapper.getStringFromImplemention(container);

        this.lines.add(
                SavedGameHeaders.SPECIAL_POSITION_CONTAINER_HEADER.value() + " " + containerImpl
        );

        this.haveTeleporters = true;
        return this;
    }

    public SandLFileWriter addHitCondition(CollisionCondition rule) {
        this.lines.add(SavedGameHeaders.HIT_CONDITION_HEADER.value()
                + " " + HitConditionMapper.getStringFromImplementation(rule));

        this.haveHitRule = true;
        return this;
    }

    public SandLFileWriter addWinCondition(WinCondition rule) {
        this.lines.add(SavedGameHeaders.WIN_CONDITION_HEADER.value() + " "
                + WinConditionMapper.getStringFromImplementation(rule));

        this.haveWinRule = true;
        return this;
    }

    public SandLFileWriter addTurnSequence(GameTurn turnSequence) {
        this.lines.add(
                SavedGameHeaders.TURN_SEQUENCE_HEADER.value() + " " + GameTurnMapper.getStringFromImplementation(turnSequence));

        this.haveTurnSequence = true;
        return this;
    }

    public SandLFileWriter addDiceRolls(List<Integer> diceRolls) {
        this.lines.add(SavedGameHeaders.DICE_RULE_HEADER.value() + " " + SavedGameHeaders.DICE_RULE_STRICT.value());
        this.lines.add(SavedGameHeaders.RANDOM_NUMBER_GENERATOR.value() + " " + GenerateRandomNumberMapper.JAVA_STL_UNSEEDED);
        this.lines.add(SavedGameHeaders.DICE_ROLLS_HEADER.value() + " " + diceRolls.size());

        for (Integer roll : diceRolls) {
            this.lines.add(Integer.toString(roll));
        }

        this.haveDiceRolls = true;
        return this;
    }

    public SandLFileWriter addPieceConfiguration(PieceConfigurationsList pieces) {
        this.lines.add(SavedGameHeaders.PIECES_HEADER.value() + " " + pieces.converters().size());

        for (PositionTrackingConverter piece : pieces.converters()) {
            this.lines.add(
                    PositionTrackingConverterMapper.getStringFromImplementation(piece));
        }

        this.havePieceConfig = true;
        return this;
    }

    // Standard builder equivalent of '.build()'
    public void write(String tag) throws SandLFileWriterException {
        // Needs all of them
        if (!this.haveBoardValues) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_BOARD);
        }
        if (!this.haveTeleporters) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_TELEPORTERS);
        }
        if (!this.haveHitRule) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_HIT_CONDITION);
        }
        if (!this.haveWinRule) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_WIN_CONDITION);
        }
        if (!this.haveTurnSequence) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_TURN_SEQUENCE);
        }
        if (!this.haveDiceRolls) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_DICE_ROLLS);
        }
        if (!this.havePieceConfig) {
            throw new SandLFileWriterException(SandLFileWriterFailures.MISSING_PIECE_CONFIG);
        }

        // Determine file name
        List<String> fileNamesInDirectory;
        try {
            fileNamesInDirectory = this.getFileNamesInDirectory();
        } catch (IOException ignored) {
            throw new SandLFileWriterException(SandLFileWriterFailures.FILE_WRITER_FAILURE);
        }
        String fileName = fileNamesInDirectory.contains(tag) ? tag + " (new)" : tag;

        Path newFile = Path.of(this.storageDirectory + "/" + fileName + SAVE_FILE_CUSTOM_EXTENSION);

        // Write the lines
        try (BufferedWriter writer = Files.newBufferedWriter(newFile)) {
            for (String line : this.lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException ignored) {
            throw new SandLFileWriterException(SandLFileWriterFailures.FILE_WRITER_FAILURE);
        }
    }

    private List<String> getFileNamesInDirectory() throws IOException {
        try (Stream<Path> paths = Files.list(this.storageDirectory)) {
            return paths
                    .filter(path -> path.getFileName().toString().endsWith(SAVE_FILE_CUSTOM_EXTENSION))
                    .map(path -> path.getFileName().toString().replace(
                            SAVE_FILE_CUSTOM_EXTENSION, ""
                    ))
                    .toList();
        }
    }
}
