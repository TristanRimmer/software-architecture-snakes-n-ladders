package uk.ac.mmu.game.infrastructure.persistence.FileSystem;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import uk.ac.mmu.game.domain.board.Board;
import uk.ac.mmu.game.domain.board.SquareBoard;
import uk.ac.mmu.game.domain.board.specialpositions.SpecialLinkedPositions;
import uk.ac.mmu.game.domain.board.specialpositions.SpecialPositionContainer;
import uk.ac.mmu.game.domain.dice.DiceRolling;
import uk.ac.mmu.game.domain.dice.GenerateRandomNumber;
import uk.ac.mmu.game.domain.dice.variations.SingleDice;
import uk.ac.mmu.game.domain.dice.variations.stream.DiceStreamFixed;
import uk.ac.mmu.game.domain.dice.variations.stream.DiceStreamUnbounded;
import uk.ac.mmu.game.domain.game.GameConfiguration;
import uk.ac.mmu.game.domain.game.gameturn.GameTurn;
import uk.ac.mmu.game.domain.rules.hitcondition.CollisionCondition;
import uk.ac.mmu.game.domain.rules.wincondition.WinCondition;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.SandLFileWriter.SandLFileWriterException;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.BoardDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.DeserialisedObjectNotCreatedException;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.GameSubcomponentDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.diceroller.DiceRollsDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.diceroller.IsDiceRuleStrictDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.generaterandomnumber.GenerateRandomNumberDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.hitcondition.HitConditionDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.positiontrackingconverter.PiecePositionTrackerDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionContainerDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.turnsequence.TurnSequenceDeserialiser;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.wincondition.WinConditionDeserialiser;
import uk.ac.mmu.game.usecase.GameIDInvalidException;
import uk.ac.mmu.game.usecase.GameRepository;
import uk.ac.mmu.game.usecase.types.GameStore;

public class FileSystemGameRepository implements GameRepository {
    // Private Error for failed serialisation
    private class FileSystemInternalError extends Exception {
        public String path;
        public String reason;

        public FileSystemInternalError(String path, String reason) {
            super(path + ", " + reason);
            this.path = path;
            this.reason = reason;
        }
    }

    private static final String USER_HOME_DIRECTORY = System.getProperty("user.home");
    private static final String BACKUP_HOME_DIRECTORY = "";
    private static final String DIRECTORY_OF_SAVES = "MMU_24854995_SandL";
    private static final String SAVE_FILE_CUSTOM_EXTENSION = "sandl";

    private final Path pathToDirectory;
    private List<String> listOfSavesAsFiles;

    public FileSystemGameRepository() {
        // Checks if it can access the home directory
        Path pathToHome = Path.of(USER_HOME_DIRECTORY);
        Path backupHomePath = Path.of(BACKUP_HOME_DIRECTORY);

        if (!Files.exists(pathToHome) && !Files.exists(backupHomePath))
            throw new FileSystemGameRepositoryRuntimeError(
                    "Could not establish a path to either the home or current working directory");

        Path chosenHome = Files.exists(pathToHome) ? pathToHome : backupHomePath;
        Path homeWithDir = Path.of(chosenHome + "/" + DIRECTORY_OF_SAVES);

        if (!Files.exists(homeWithDir)) {
            try {
                Files.createDirectory(homeWithDir);
            } catch (IOException e) {
                throw new FileSystemGameRepositoryRuntimeError(
                        "Could not create a directory for storing game saves: " + e.getMessage());
            }
        }

        System.out.println("(Established link to Game-Store Directory at " + homeWithDir.toString() + ")");

        // If here, there is an established path to the save directory
        this.pathToDirectory = homeWithDir;
        this.listOfSavesAsFiles = new ArrayList<>();

        try {
            List<Path> possibleSaves = Files.list(this.pathToDirectory).toList();

            for (Path file : possibleSaves) {
                if (Files.isDirectory(file))
                    continue;

                if (!file.getFileName().toString().endsWith("." + SAVE_FILE_CUSTOM_EXTENSION))
                    continue;

                this.listOfSavesAsFiles.add(this.getNameFromFile(file.getFileName().toString()));
            }
        } catch (IOException e) {
            throw new FileSystemGameRepositoryRuntimeError(
                    "Could not establish existing saves in save directory: " + e.getMessage());
        }
    }

    private GameStore serialiseGameFileToGameStore(Path file) throws FileSystemInternalError {
        // Instantiating them outside the map rather than explicitly in the map means i can avoid casts
        // when calling getObject()
        WinConditionDeserialiser winConditionDeserialiser = 
            new WinConditionDeserialiser(SavedGameHeaders.WIN_CONDITION_HEADER.value());
        HitConditionDeserialiser hitConditionDeserialiser = 
            new HitConditionDeserialiser(SavedGameHeaders.HIT_CONDITION_HEADER.value());
        TurnSequenceDeserialiser turnSequenceDeserialiser = 
            new TurnSequenceDeserialiser(SavedGameHeaders.TURN_SEQUENCE_HEADER.value());
        SpecialPositionDeserialiser specialPositionDeserialiser = 
            new SpecialPositionDeserialiser(SavedGameHeaders.SPECIAL_POSITION_HEADER.value());
        SpecialPositionContainerDeserialiser specialPositionContainerDeserialiser = 
            new SpecialPositionContainerDeserialiser(
                SavedGameHeaders.BOARD_SIZE_HEADER.value(), 
                SavedGameHeaders.SPECIAL_POSITION_CONTAINER_HEADER.value()
            );
        BoardDeserialiser boardDeserialiser = 
            new BoardDeserialiser(SquareBoard.class, SavedGameHeaders.BOARD_SIZE_HEADER.value());
        PiecePositionTrackerDeserialiser piecePositionTrackerDeserialiser = 
            new PiecePositionTrackerDeserialiser(SavedGameHeaders.PIECES_HEADER.value());
        GenerateRandomNumberDeserialiser randomNumberDeserialiser = 
            new GenerateRandomNumberDeserialiser(SavedGameHeaders.RANDOM_NUMBER_GENERATOR.value());
        DiceRollsDeserialiser diceRollsDeserialiser = 
            new DiceRollsDeserialiser(SavedGameHeaders.DICE_ROLLS_HEADER.value());
        IsDiceRuleStrictDeserialiser diceRuleDeserialiser = 
            new IsDiceRuleStrictDeserialiser(
                SavedGameHeaders.DICE_RULE_HEADER.value(), 
                SavedGameHeaders.DICE_RULE_STRICT.value(), 
                SavedGameHeaders.DICE_RULE_LENIENT.value());

        List<GameSubcomponentDeserialiser<?>> deserialisers = new ArrayList<>(
            List.of(
                winConditionDeserialiser, 
                hitConditionDeserialiser, 
                turnSequenceDeserialiser, 
                specialPositionDeserialiser, 
                specialPositionContainerDeserialiser,
                boardDeserialiser, 
                piecePositionTrackerDeserialiser, 
                randomNumberDeserialiser,
                diceRollsDeserialiser,
                diceRuleDeserialiser
            )
        );

        try (BufferedReader reader = new BufferedReader(new FileReader(file.toString()))) {
            String currentLine;

            while ((currentLine = reader.readLine()) != null) {
                for (GameSubcomponentDeserialiser<?> obj : deserialisers) {
                    obj.loadNextLine(currentLine);
                }
            }
        } catch (IOException e) {
            throw new FileSystemInternalError(file.getFileName().toString(), "Error Reading the game file");
        }

        try {
            WinCondition winCondition = winConditionDeserialiser.getObject();
            CollisionCondition collisionCondition = hitConditionDeserialiser.getObject();
            GameTurn turnSequence = turnSequenceDeserialiser.getObject();
            boolean isStrictDiceRules = diceRuleDeserialiser.getObject();
            GenerateRandomNumber randomNumberGenerator = randomNumberDeserialiser.getObject();
            ArrayList<Integer> diceRolls = diceRollsDeserialiser.getObject();
            PieceConfigurationsList pieceMoveset =  piecePositionTrackerDeserialiser.getObject();
            SpecialPositionContainer specialPositionContainer = specialPositionContainerDeserialiser.getObject();
            ArrayList<SpecialLinkedPositions> specialPositions = specialPositionDeserialiser.getObject();
            Board board = boardDeserialiser.getObject();

            for (SpecialLinkedPositions positions : specialPositions) {
                specialPositionContainer.registerNewSpecialPosition(positions);
            }

            DiceRolling diceRoller = isStrictDiceRules ? new DiceStreamFixed(diceRolls)
                : new DiceStreamUnbounded(diceRolls, new SingleDice(randomNumberGenerator, 6));

            return new GameStore(
                new GameConfiguration(
                    winCondition, 
                    collisionCondition, 
                    diceRoller, 
                    board, 
                    specialPositionContainer, 
                    turnSequence
                ), 
                pieceMoveset, 
                diceRolls, 
                this.getNameFromFile(file.getFileName().toString()));
        } catch (DeserialisedObjectNotCreatedException e) {
            throw new FileSystemInternalError(file.getFileName().toString(),
                    "Game File did not specify all required configurations: " + e);
        }
    }

    @Override
    public void saveGame(GameStore gameData) {
        String fileName = gameData.tag();
        GameConfiguration config = gameData.configuration();

        SandLFileWriter writer = new SandLFileWriter(this.pathToDirectory);

        try {

            writer.addBoardProperties(config.board())
            .addWinCondition(config.winEvaluator())
            .addHitCondition(config.collisionEvaluator())
            .addPieceConfiguration(gameData.pieces())
            .addDiceRolls(gameData.diceRolls())
            .addTeleporterProperties(config.specialPositions())
            .addTurnSequence(config.turnSequence())
            .write(fileName);

        } catch (SandLFileWriterException e) {
            System.out.println("There was a problem trying to saved your game: " + e.getMessage());
            return;
        }

        System.out.println("Successfully saved your game");

        this.listOfSavesAsFiles.add(gameData.tag());
    }

    @Override
    public GameStore loadGame(int gameID) throws GameIDInvalidException {
        if (gameID < 0 || gameID > this.listOfSavesAsFiles.size())
            throw new GameIDInvalidException("Game Index/ID out of range");

        String file = this.listOfSavesAsFiles.get(gameID);

        try {
            return this.serialiseGameFileToGameStore(
                Path.of(this.pathToDirectory + "/" + file + SandLFileWriter.SAVE_FILE_CUSTOM_EXTENSION)
            );
        } catch (FileSystemInternalError e) {
            throw new GameIDInvalidException("Game Was unable to be serialised: " + e.path + " due to " + e.reason);
        }
    }

    @Override
    public List<String> getSavedGameOptions() {
        return this.listOfSavesAsFiles;
    }

    private String getNameFromFile(String fileName) {
        return fileName.substring(
                0,
                fileName.length() - SandLFileWriter.SAVE_FILE_CUSTOM_EXTENSION.length());
    }
}
