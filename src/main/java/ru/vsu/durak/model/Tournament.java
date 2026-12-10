
package ru.vsu.durak.model;

import java.util.List;
import java.util.ArrayList;

/** Турнир двух стратегий. */
public class Tournament {

    /** Проведение серии партий. */
    public List<Integer> run(int pairs, long seed,
                             boolean podkidnoy) {

        if (pairs <= 0) {
            throw new IllegalArgumentException(
                    "Нужно хотя бы две партии");
        }

        List<Integer> results = new ArrayList<>();

        for (int i = 0; i < pairs; i++) {

            results.add(playGame(seed + i, false, podkidnoy));
            results.add(playGame(seed + i, true, podkidnoy));
        }

        return results;
    }

    // Проведение одной партии.
    private int playGame(long seed, boolean swap,
                         boolean podkidnoy) {

        List<BotStrategy> bots = new ArrayList<>();

        // Определяем порядок ботов.
        if (swap) {
            bots.add(new TransferBot());
            bots.add(new SimpleBot());
        } else {
            bots.add(new SimpleBot());
            bots.add(new TransferBot());
        }

        BotGame game = new BotGame(
                List.of("Игрок 1", "Игрок 2"),
                bots,
                seed
        );

        if (podkidnoy) {
            game.getState().disableTransfers();
        }

        game.play();

        int loser = game.getState().getLoserIndex();

        // Проверяем ничью.
        if (loser == -1) {
            return -1;
        }

        int winner = 1 - loser;

        if (swap) {
            winner = 1 - winner;
        }

        return winner;
    }
}
