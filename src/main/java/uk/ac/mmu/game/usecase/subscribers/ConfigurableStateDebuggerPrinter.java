package uk.ac.mmu.game.usecase.subscribers;

import uk.ac.mmu.game.domain.events.ConfigurableStateRelatedEventSubscriber;
import uk.ac.mmu.game.domain.events.types.ConfigurableStateRelatedEvent;
import uk.ac.mmu.game.domain.events.types.HitConditionsPreventedMove;
import uk.ac.mmu.game.domain.events.types.WinConditionPreventedWin;
import uk.ac.mmu.game.infrastructure.output.TextOutputHandler;

public final class ConfigurableStateDebuggerPrinter implements ConfigurableStateRelatedEventSubscriber{
    private final TextOutputHandler output;

    public ConfigurableStateDebuggerPrinter(TextOutputHandler outputStrategy) {
        this.output = outputStrategy;
    }
    @Override
    public void notify(ConfigurableStateRelatedEvent event) {
        switch (event) {
            case HitConditionsPreventedMove ev -> this.action(ev);
            case WinConditionPreventedWin ev -> this.action(ev);
        }
    }

    private void action(HitConditionsPreventedMove event) {
        this.output.println("[DEBUG]: hit conditions prevent move.");
    }

    private void action(WinConditionPreventedWin event) {
        this.output.println("[DEBUG]: win conditions prevent win. piece now internally at " + event.piece().getCurrentPosition());
    }
}
