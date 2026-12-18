
package ru.vsu.durak.model;

import java.util.List;
import java.util.Comparator;
import java.util.Objects;

/** Простой бот. */
public class SimpleBot implements BotStrategy {

    /**
     * Выбирает самую слабую допустимую карту атаки.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @return карта атаки или null
     */
    @Override
    public Card chooseAttack(GameState state, int playerIndex) {
        Objects.requireNonNull(state);

        if (state.isFinished() || state.isOut(playerIndex)
                || playerIndex == state.getDefenderIndex()) return null;

        List<TablePair> table = state.getTable();

        if (table.isEmpty() && playerIndex != state.getAttackerIndex()) return null;
        if (!table.isEmpty() && table.size() >= state.getAttackLimit()) return null;

        Player player = state.getPlayers().get(playerIndex);
        Card bestCard = null;
        Comparator<Card> order = CardOrder.byStrength(state.getTrumpSuit());

        // Выбираем самую слабую допустимую карту.
        for (Card card : player.getHand()) {
            if (canAttack(card, table)) {
                if (bestCard == null || order.compare(card, bestCard) < 0) {
                    bestCard = card;
                }
            }
        }

        return bestCard;
    }

    /**
     * Выбирает самую слабую карту, которая может отбить атаку.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @param attack карта атаки
     * @return карта защиты или null
     */
    @Override
    public Card chooseDefense(GameState state, int playerIndex, Card attack) {
        Objects.requireNonNull(state);
        Objects.requireNonNull(attack);

        if (state.isTaking() || playerIndex != state.getDefenderIndex()) return null;

        Player player = state.getPlayers().get(playerIndex);
        Suit trump = state.getTrumpSuit();
        Comparator<Card> order = CardOrder.byStrength(trump);
        Card bestCard = null;

        // Ищем самую слабую карту, которой можно отбиться.
        for (Card card : player.getHand()) {
            if (card.beats(attack, trump)) {
                if (bestCard == null || order.compare(card, bestCard) < 0) {
                    bestCard = card;
                }
            }
        }

        return bestCard;
    }

    // Проверяем, можно ли подкинуть карту.
    private boolean canAttack(Card card, List<TablePair> table) {

        // На пустой стол можно ходить любой картой.
        if (table.isEmpty()) {
            return true;
        }

        for (TablePair pair : table) {
            if (card.rank() == pair.attack().rank()) {
                return true;
            }

            Card defense = pair.defense();

            if (defense != null && card.rank() == defense.rank()) {
                return true;
            }
        }

        return false;
    }
}
