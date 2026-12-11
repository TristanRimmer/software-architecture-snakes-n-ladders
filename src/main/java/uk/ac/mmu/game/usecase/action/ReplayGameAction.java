package uk.ac.mmu.game.usecase.action;

import uk.ac.mmu.game.domain.events.GameEventPublisher;
import uk.ac.mmu.game.domain.game.Game;
import uk.ac.mmu.game.domain.game.GameConfiguration;
import uk.ac.mmu.game.domain.util.PieceConfigurationsList;
import uk.ac.mmu.game.infrastructure.input.CommandLineInterface;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;
import uk.ac.mmu.game.usecase.GameIDInvalidException;
import uk.ac.mmu.game.usecase.GameRepository;
import uk.ac.mmu.game.usecase.subscribers.MetadataDumper;
import uk.ac.mmu.game.usecase.types.GameStore;

public final class ReplayGameAction implements GameAction {
    private final GameEventPublisher publisher;
    private final GameRepository repository;
    
    public ReplayGameAction(
        GameEventPublisher publisher,
        GameRepository repository
    ) {
        this.publisher = publisher;
        this.repository = repository;
    }

    @Override 
    public void run(TextOutputHandler outputStrategy) {
        // Before anything, make sure this was a valid option to begin with
        if (this.repository.getSavedGameOptions().isEmpty()) {
            System.out.println("There are currently no saved games");
            return;
        }

        int gameChoice = CommandLineInterface.pickOptionNumberFromList(
            "Choose which game to load: ", this.repository.getSavedGameOptions());

        GameStore gameStore;
        try {
            gameStore = this.repository.loadGame(gameChoice);    
        } catch (GameIDInvalidException e) {
            System.out.println("Error: The chosen game could not be serialised due to: " + e.getMessage());
            System.out.println("Ensure that the game you chose to load is valid. Continuing..");
            return;
        }

        GameConfiguration config = gameStore.configuration();
        PieceConfigurationsList pieces = gameStore.pieces();

        this.publisher.registerNewSubscriber(new MetadataDumper(config, pieces, outputStrategy));

        Game game = new Game(config, pieces, this.publisher);

        game.play();
    }

    @Override
    public boolean endOfSession() {
        return false;
    }
}
