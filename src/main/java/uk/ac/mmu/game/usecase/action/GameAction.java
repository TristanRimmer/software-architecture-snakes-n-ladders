package uk.ac.mmu.game.usecase.action;

import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;

public interface GameAction {
    void run(TextOutputHandler outputStrategy);

    boolean endOfSession();
}
