package uk.ac.mmu.game.usecase.action;

import java.util.ArrayList;
import java.util.List;

import uk.ac.mmu.game.domain.events.GameEventPublisher;
import uk.ac.mmu.game.domain.game.Game;
import uk.ac.mmu.game.domain.game.GameConfiguration;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.contextsource.HardCodedGameConfigurationSource;
import uk.ac.mmu.game.infrastructure.contextsource.HardCodedPieceConfigurationSource;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;
import uk.ac.mmu.game.usecase.subscribers.ConfigurableStateDebuggerPrinter;
import uk.ac.mmu.game.usecase.subscribers.GameRelatedEventPrinter;
import uk.ac.mmu.game.usecase.subscribers.MetadataDumper;
import uk.ac.mmu.game.usecase.subscribers.PieceRelatedEventPrinter;
import uk.ac.mmu.game.usecase.subscribers.TurnsTracker;

public class MultipleGameDemoAction implements GameAction {

    private final List<GameConfiguration> configurationsList;
    private final List<PieceConfigurationsList> pieceTypesList;

    public MultipleGameDemoAction() {
        this.pieceTypesList = new ArrayList<>(List.of(
                HardCodedPieceConfigurationSource.getTwoPieces(),
                HardCodedPieceConfigurationSource.getPieceConfigList(),
                HardCodedPieceConfigurationSource.getPieceConfigList(),
                HardCodedPieceConfigurationSource.getPieceConfigList()
        ));
        this.configurationsList = new ArrayList<>(List.of(
                HardCodedGameConfigurationSource.basicGameConfiguration(),
                HardCodedGameConfigurationSource.largerGridWithDoubleDice(),
                HardCodedGameConfigurationSource.alternativeGameRunConditions(),
                HardCodedGameConfigurationSource.getGameConfiguration()
        ));

        assert (this.pieceTypesList.size() == this.configurationsList.size());
    }

    @Override
    public void run(TextOutputHandler outputStrategy) {
        for (int gameNumber = 0; gameNumber < this.configurationsList.size(); gameNumber++) {
            PieceConfigurationsList currPieces = this.pieceTypesList.get(gameNumber);
            GameConfiguration currGame = this.configurationsList.get(gameNumber);

            GameEventPublisher publisher = new GameEventPublisher();
            MetadataDumper metadataDumper = new MetadataDumper(currGame, currPieces, outputStrategy);

            publisher.registerNewSubscriber(metadataDumper);
            publisher.registerNewSubscriber(new PieceRelatedEventPrinter(outputStrategy));
            publisher.registerNewSubscriber(new GameRelatedEventPrinter(outputStrategy));
            publisher.registerNewSubscriber(new ConfigurableStateDebuggerPrinter(outputStrategy));
            publisher.registerNewSubscriber(new TurnsTracker(outputStrategy));

            Game game = new Game(currGame, currPieces, publisher);

            game.play();
        }
    }

    @Override
    public boolean endOfSession() {
        return false;
    }

}
