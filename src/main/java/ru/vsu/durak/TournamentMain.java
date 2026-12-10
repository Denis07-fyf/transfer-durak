
package ru.vsu.durak;

import ru.vsu.durak.model.Tournament;
import java.util.List;

/** Запуск турнира ботов. */
public class TournamentMain {

    public static void main(String[] args) {

        Tournament tournament = new Tournament();

        System.out.println("ПЕРЕВОДНОЙ ДУРАК");
        printResults(tournament.run(50, 42, false));

        System.out.println("\nПОДКИДНОЙ ДУРАК");
        printResults(tournament.run(50, 42, true));
    }

    // Подсчёт результатов турнира.
    private static void printResults(List<Integer> results) {

        int simpleWins = 0;
        int transferWins = 0;
        int draws = 0;

        for (int result : results) {

            if (result == 0) {
                simpleWins++;
            } else if (result == 1) {
                transferWins++;
            } else {
                draws++;
            }
        }

        System.out.println("Всего партий: " + results.size());
        System.out.println("Простой бот: " + simpleWins);
        System.out.println("Переводящий бот: " + transferWins);
        System.out.println("Ничьи: " + draws);
    }
}
