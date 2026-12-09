
package ru.vsu.durak.model;

import java.util.List;
import java.util.Comparator;

/** Переводящий бот. */
public class TransferBot extends SimpleBot {

    /** Выбор карты для перевода атаки. */
    @Override
    public Card chooseTransfer(GameState state, int playerIndex) {

        // Проверяем, разрешён ли перевод.
        if (!state.isTransferAllowed() || state.isTaking() || state.isFinished()
                || playerIndex != state.getDefenderIndex()) return null;

        List<TablePair> table = state.getTable();

        if (table.isEmpty() || table.size() >= GameState.MAX_ATTACK_CARDS) return null;

        // Проверяем карты на столе.
        for (TablePair pair : table) {
            if (pair.isDefended() || pair.attack().rank() != table.getFirst().attack().rank()) {
                return null;
            }
        }

        // Проверяем количество карт следующего игрока.
        int nextPlayer = state.nextActiveAfter(playerIndex);

        if (state.getPlayers().get(nextPlayer).getCardCount() < table.size() + 1) {
            return null;
        }

        Rank rank = table.getFirst().attack().rank();
        Player player = state.getPlayers().get(playerIndex);
        Comparator<Card> order = CardOrder.byStrength(state.getTrumpSuit());
        Card bestCard = null;

        // Ищем самую слабую карту нужного достоинства.
        for (Card card : player.getHand()) {
            if (card.rank() == rank) {
                if (bestCard == null || order.compare(card, bestCard) < 0) {
                    bestCard = card;
                }
            }
        }

        return bestCard;
    }
}
