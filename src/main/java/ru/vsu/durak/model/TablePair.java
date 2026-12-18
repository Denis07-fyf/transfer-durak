package ru.vsu.durak.model;

import java.util.Objects;

/**
 * Пара карт на столе: атака и, возможно, защита.
 *
 * @param attack атакующая карта
 * @param defense карта защиты или null
 */
public record TablePair(Card attack, Card defense) {
    /**
     * Создаёт пару, в которой атакующая карта обязательна.
     *
     * @param attack атакующая карта
     * @param defense карта защиты или null
     * @throws NullPointerException если атакующая карта не указана
     */
    public TablePair {
        Objects.requireNonNull(attack);
    }

    /**
     * Показывает, отбита ли атакующая карта.
     *
     * @return true, если карта отбита
     */
    public boolean isDefended() {
        return defense != null;
    }
}
