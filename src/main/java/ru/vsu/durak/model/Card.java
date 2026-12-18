package ru.vsu.durak.model;

import java.util.Objects;

/**
 * Карта с достоинством и мастью.
 *
 * @param rank достоинство карты
 * @param suit масть карты
 */
public record Card(Rank rank, Suit suit) {

    /**
     * Создаёт карту с указанными достоинством и мастью.
     *
     * @param rank достоинство карты
     * @param suit масть карты
     * @throws NullPointerException если масть или достоинство не указаны
     */
    public Card {
        Objects.requireNonNull(rank);
        Objects.requireNonNull(suit);
    }

    /**
     * Проверяет, может ли эта карта побить атаку.
     *
     * @param attack карта атаки
     * @param trump козырная масть
     * @return true, если карта может отбить атаку
     */
    public boolean beats(Card attack, Suit trump) {
        Objects.requireNonNull(attack);
        Objects.requireNonNull(trump);
        if (suit == attack.suit()) {
            return rank.strength() > attack.rank().strength();
        }
        return suit == trump && attack.suit() != trump;
    }

    /**
     * Возвращает название карты, например 6♠.
     *
     * @return достоинство и знак масти
     */
    @Override
    public String toString() {
        return rank.label() + suit.symbol();
    }
}
