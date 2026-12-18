package ru.vsu.durak.model;

/** Правила выбора ходов ботом. Сама стратегия не изменяет партию. */
public interface BotStrategy {
    /**
     * Выбирает карту для атаки или подкидывания; null, если ходить нечем.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @return карта атаки или null
     */
    Card chooseAttack(GameState state, int playerIndex);

    /**
     * Выбирает карту защиты для одной атаки; null, если отбиться нечем.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @param attack карта, которую нужно отбить
     * @return карта защиты или null
     */
    Card chooseDefense(GameState state, int playerIndex, Card attack);

    /**
     * Выбирает карту для перевода; null, если перевод не нужен.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @return карта перевода или null
     */
    default Card chooseTransfer(GameState state, int playerIndex) {
        return null;
    }
}
