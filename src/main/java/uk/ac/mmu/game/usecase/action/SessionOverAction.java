package uk.ac.mmu.game.usecase.action;

import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;

public class SessionOverAction implements GameAction {
    @Override
    public void run(TextOutputHandler outputStrategy) {}

    @Override
    public boolean endOfSession() {
        return true;
    }
}
