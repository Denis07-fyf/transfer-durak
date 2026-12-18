package ru.vsu.durak.model;

/**
 * Одно событие для журнала партии и интерфейса.
 *
 * @param type вид события
 * @param playerIndex индекс игрока или -1, если игрок не указан
 * @param card карта события или null
 * @param pairIndex индекс пары на столе или -1
 */
public record GameEvent(Type type, int playerIndex, Card card, int pairIndex) {
    /** Возможные действия и результаты завершения раунда. */
    public enum Type {
        ATTACK, DEFEND, TRANSFER, SHOW_TRUMP,
        TAKE, PICKUP, BITO, GAME_OVER
    }
}
