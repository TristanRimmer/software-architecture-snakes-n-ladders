package uk.ac.mmu.game;

import java.util.List;

import uk.ac.mmu.game.domain.events.GameEventPublisher;
import uk.ac.mmu.game.domain.game.GameConfiguration;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.contextsource.HardCodedGameConfigurationSource;
import uk.ac.mmu.game.infrastructure.contextsource.HardCodedGameRepositorySource;
import uk.ac.mmu.game.infrastructure.contextsource.HardCodedPieceConfigurationSource;
import uk.ac.mmu.game.infrastructure.input.CommandLineInterface;
import uk.ac.mmu.game.infrastructure.output.StylisedPrinter;
import uk.ac.mmu.game.infrastructure.output.SystemOut;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;
import uk.ac.mmu.game.usecase.GameRepository;
import uk.ac.mmu.game.usecase.action.GameAction;
import uk.ac.mmu.game.usecase.action.MultipleGameDemoAction;
import uk.ac.mmu.game.usecase.action.NewGameAction;
import uk.ac.mmu.game.usecase.action.ReplayGameAction;
import uk.ac.mmu.game.usecase.action.SessionOverAction;
import uk.ac.mmu.game.usecase.subscribers.GameRelatedEventPrinter;
import uk.ac.mmu.game.usecase.subscribers.PieceRelatedEventPrinter;
import uk.ac.mmu.game.usecase.subscribers.TurnsTracker;

public class HardCodedApplication {

    private static final List<String> PLAY_OPTIONS = List.of("New", "Replay", "Multiple Games Demo", "Exit");

    public static void main(String[] args) {

        GameRepository repository = HardCodedGameRepositorySource.getGameRepository();
        final TextOutputHandler OUTPUT_STRATEGY = new SystemOut();

        while (true) {
            StylisedPrinter.printBanner(new SystemOut(), "Snakes & Ladders");

            // Not configurable
            GameEventPublisher publisher = new GameEventPublisher();
            publisher.registerNewSubscriber(new PieceRelatedEventPrinter(OUTPUT_STRATEGY));
            publisher.registerNewSubscriber(new GameRelatedEventPrinter(OUTPUT_STRATEGY));
            publisher.registerNewSubscriber(new TurnsTracker(OUTPUT_STRATEGY));

            GameAction action = switch (CommandLineInterface.pickOptionNumberFromList(
                    "Choose how you would like to source a game",
                    PLAY_OPTIONS)) {
                case 0 -> {
                    GameConfiguration config = HardCodedGameConfigurationSource.getExoticGameConfiguration();
                    PieceConfigurationsList pieces = HardCodedPieceConfigurationSource.getFourPieces();

                    yield new NewGameAction(
                    config,
                    pieces,
                    publisher,
                    repository
                    );
                }
                case 1 ->
                    new ReplayGameAction(
                    publisher,
                    repository
                    );
                case 2 ->
                    new MultipleGameDemoAction();
                default ->
                    new SessionOverAction();
            };
            if (action.endOfSession()) {
                return;
            }

            action.run(OUTPUT_STRATEGY);
        }
    }
}
