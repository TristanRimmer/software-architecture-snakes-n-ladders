package uk.ac.mmu.game.usecase.subscribers;

import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import uk.ac.mmu.game.domain.board.specialpositions.SpecialLinkedPositions;
import uk.ac.mmu.game.domain.board.specialpositions.SpecialPositionContainer;
import uk.ac.mmu.game.domain.dice.DiceRolling;
import uk.ac.mmu.game.domain.dice.variations.SingleDice;
import uk.ac.mmu.game.domain.dice.variations.TwoDice;
import uk.ac.mmu.game.domain.dice.variations.stream.DiceStreamFixed;
import uk.ac.mmu.game.domain.dice.variations.stream.DiceStreamUnbounded;
import uk.ac.mmu.game.domain.events.GameRelatedEventSubscriber;
import uk.ac.mmu.game.domain.events.types.BetterGameStateTransition;
import uk.ac.mmu.game.domain.events.types.DiceRolled;
import uk.ac.mmu.game.domain.events.types.GameRelatedEvent;
import uk.ac.mmu.game.domain.events.types.TurnChange;
import uk.ac.mmu.game.domain.game.GameConfiguration;
import uk.ac.mmu.game.domain.game.state.Ready;
import uk.ac.mmu.game.domain.pieces.positiontrackers.PositionTrackingConverter;
import uk.ac.mmu.game.domain.util.GridPosition;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.output.StylisedPrinter;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.hitcondition.HitConditionMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.positiontrackingconverter.PositionTrackingConverterMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionContainerMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.teleporter.SpecialPositionMapper;
import uk.ac.mmu.game.infrastructure.persistence.FileSystem.componentdeserialisers.wincondition.WinConditionMapper;

public final class MetadataDumper implements GameRelatedEventSubscriber {

    private final GameConfiguration gameConfig;
    private final PieceConfigurationsList pieces;
    private final TextOutputHandler output;

    public MetadataDumper(GameConfiguration config, PieceConfigurationsList pieces, TextOutputHandler outputStrategy) {
        this.gameConfig = config;
        this.pieces = pieces;
        this.output = outputStrategy;
    }

    @Override
    public void notify(GameRelatedEvent event) {
        switch (event) {
            case BetterGameStateTransition ev ->
                this.action(ev);
            case DiceRolled ev -> {}
            case TurnChange ev -> {}
        }
    }

    private void action(BetterGameStateTransition event) {

        if (!event.state().equals(Ready.class)) {
            return;
        }

        StylisedPrinter.printSubheading(output, "Game Configuration");

        output.println("-> Board Dimensions: " + new GridPosition(
                gameConfig.board().getBoardWidth().getValue(),
                gameConfig.board().getBoardHeight().getValue()));

        final SpecialPositionContainer container = this.gameConfig.specialPositions();
        final List<SpecialLinkedPositions> specialPositions = container.getSpecialPositions();

        output.println("- Teleporters Rule: " + SpecialPositionContainerMapper.getStringFromImplemention(container));
        output.println("- Number of Teleporter-Pairs: " + specialPositions.size());

        if (!specialPositions.isEmpty()) {
            output.println("- Variety of types being used: ");
            String types = "";
            for (SpecialLinkedPositions pos : specialPositions) {
                String asString = SpecialPositionMapper.getStringFromImplemention(pos);
                if (!types.contains(asString)) {
                    String points = pos.getListOfSpecialPositions()
                                       .stream()
                                       .map(Object::toString)
                                       .collect(Collectors.joining(", "));

                    types = (types.isEmpty()) ? 
                        "--- " + asString + ": " + points :
                        types + "\n" + "--- " + asString + ": " + points;

                }
            }
            output.println(types);
        }

        String winConditionAsString = WinConditionMapper.getStringFromImplementation(gameConfig.winEvaluator());
        String hitConditionAsString = HitConditionMapper.getStringFromImplementation(gameConfig.collisionEvaluator());

        output.println("- Win Condition: " + winConditionAsString);
        output.println("- Hit Condition: " + hitConditionAsString);

        final DiceRolling diceStrategy = gameConfig.diceRoller();

        // TODO: is there a type safe way? Is making the DiceStrategy a sealed interface okay here
        if (diceStrategy instanceof SingleDice) {
            output.println("- Number of dice: 1xD" + diceStrategy.getMaxPossibleRoll());
        } else if (diceStrategy instanceof TwoDice) {
            output.println("- Number of dice: 2xD" + diceStrategy.getMaxPossibleRoll());
        } else if (diceStrategy instanceof DiceStreamFixed) {
            output.println("- Dice Rolls Pre Recorded: 1x D" + diceStrategy.getMaxPossibleRoll());
            output.println("- The dice rule is Strict. If the list of rolls is exhausted, the program will intentionally crash");
        } else if (diceStrategy instanceof DiceStreamUnbounded) {
            output.println("- Dice Rolls Pre Recorded: 1x D" + diceStrategy.getMaxPossibleRoll());
            output.println("- The dice rule is lenient. If the list of rolls is exhausted, the program will automatically generate more");
        }

        StylisedPrinter.printSubheading(output, "Piece Configuration");
        final List<PositionTrackingConverter> listOfPieces = this.pieces.converters();

        output.println("- Number of Pieces: " + listOfPieces.size());
        output.println("- Starting corner of each piece (in order): ");

        for (PositionTrackingConverter p : listOfPieces) {
            output.println("--- " + PositionTrackingConverterMapper.getStringFromImplementation(p));
        }
    }
}
