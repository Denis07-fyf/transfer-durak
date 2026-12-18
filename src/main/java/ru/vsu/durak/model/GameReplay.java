
package ru.vsu.durak.model;

import java.util.ArrayList;
import java.util.List;

/** Воспроизведение партии по журналу. */
public class GameReplay {

    /**
     * Воспроизводит всю партию.
     *
     * @param original исходный движок с журналом событий
     * @return новый движок с восстановленным состоянием
     */
    public GameEngine replay(GameEngine original) {
        return replay(original, original.getEvents().size());
    }

    /**
     * Воспроизводит партию до выбранного события.
     *
     * @param original исходный движок
     * @param step количество событий для повтора
     * @return новый движок с восстановленным состоянием
     * @throws IllegalArgumentException если номер события неверный
     */
    public GameEngine replay(GameEngine original, int step) {
        GameState old = original.getState();
        List<String> names = new ArrayList<>();
        for (Player player : old.getPlayers()) {
            names.add(player.getName());
        }
        GameState state = new GameState(
                names,
                old.getSeed(),
                old.isFirstRoundTransferAllowed()
        );

        if (old.isTransfersDisabled()) {
            state.disableTransfers();
        }

        GameEngine engine = new GameEngine(state);
        List<GameEvent> events = original.getEvents();
        if (step < 0 || step > events.size()) {
            throw new IllegalArgumentException("Неверный номер события");
        }
        for (int i = 0; i < step; i++) {
            GameEvent event = events.get(i);
            int index = event.playerIndex();
            Card card = event.card();
            switch (event.type()) {
                case ATTACK: engine.attack(index, card); break;
                case DEFEND: engine.defend(index, card, event.pairIndex()); break;
                case TRANSFER: engine.transfer(index, card); break;
                case SHOW_TRUMP: engine.transferByShowingTrump(index, card); break;
                case TAKE: engine.take(index); break;
                case PICKUP:
                case BITO: engine.finishRound(); break;
                case GAME_OVER: break;
            }
        }
        return engine;
    }
}
