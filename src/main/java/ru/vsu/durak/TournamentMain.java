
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

        // Подсчитываем победы простого бота.
        long simpleWins = results.stream()
                .filter(result -> result == 0)
                .count();

        // Подсчитываем победы переводящего бота.
        long transferWins = results.stream()
                .filter(result -> result == 1)
                .count();

        // Подсчитываем ничьи.
        long draws = results.stream()
                .filter(result -> result == -1)
                .count();

        double simplePercent = simpleWins * 100.0 / results.size();
        double transferPercent = transferWins * 100.0 / results.size();

        System.out.println("Всего партий: " + results.size());
        System.out.println("Простой бот: " + simpleWins);
        System.out.println("Переводящий бот: " + transferWins);
        System.out.println("Ничьи: " + draws);

        System.out.printf("Победы простого бота: %.2f%%%n",
                simplePercent);

        System.out.printf("Победы переводящего бота: %.2f%%%n",
                transferPercent);
    }
}
