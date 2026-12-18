
package ru.vsu.durak.model;

import java.util.Comparator;
import java.util.Objects;

/** Сравнение карт по силе. */
public final class CardOrder {

    private CardOrder() {
    }

    /**
     * Создаёт компаратор для сравнения карт.
     *
     * @param trump козырная масть
     * @return компаратор от слабой карты к сильной
     */
    public static Comparator<Card> byStrength(Suit trump) {
        Objects.requireNonNull(trump);

        return (first, second) -> {

            boolean firstTrump = first.suit() == trump;
            boolean secondTrump = second.suit() == trump;

            // Козырь сильнее обычной карты.
            if (firstTrump && !secondTrump) {
                return 1;
            }

            if (!firstTrump && secondTrump) {
                return -1;
            }

            // Сравниваем достоинства карт.
            int firstStrength = first.rank().strength();
            int secondStrength = second.rank().strength();

            if (firstStrength > secondStrength) {
                return 1;
            }

            if (firstStrength < secondStrength) {
                return -1;
            }

            // При равенстве сравниваем масти.
            return Integer.compare(
                    first.suit().ordinal(),
                    second.suit().ordinal()
            );
        };
    }
}
