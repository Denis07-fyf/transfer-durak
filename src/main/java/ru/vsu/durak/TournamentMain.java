
package ru.vsu.durak;

import ru.vsu.durak.model.Tournament;
import java.util.List;

public class TournamentMain {

    public static void main(String[] args) throws Exception {

        Tournament tournament = new Tournament();

        // Последовательный турнир.
        long start = System.currentTimeMillis();

        List<Integer> first = tournament.run(500, 42, false);

        long firstTime = System.currentTimeMillis() - start;

        // Параллельный турнир.
        start = System.currentTimeMillis();

        List<Integer> second =
                tournament.runParallel(500, 42, false);

        long secondTime = System.currentTimeMillis() - start;

        System.out.println("Последовательный турнир:");
        printResults(first);
        System.out.println("Время: " + firstTime + " мс");

        System.out.println("\nПараллельный турнир:");
        printResults(second);
        System.out.println("Время: " + secondTime + " мс");

        System.out.println("\nРезультаты совпадают: "
                + first.equals(second));

        System.out.println("\nПодкидной режим:");
        printResults(tournament.run(500, 42, true));
    }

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
