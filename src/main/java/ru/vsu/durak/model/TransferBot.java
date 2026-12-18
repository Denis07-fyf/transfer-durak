
package ru.vsu.durak.model;

import java.util.List;
import java.util.Comparator;
import java.util.ArrayList;

/** Переводящий бот. */
public class TransferBot extends SimpleBot {

    /**
     * Выбирает карту для перевода, если это разрешено и выгодно.
     *
     * @param state состояние игры
     * @param playerIndex индекс бота
     * @return карта перевода или null
     */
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

        if (bestCard == null) {
            return null;
        }

        if (isTransferUseful(state, player, bestCard)) {
            return bestCard;
        }

        return null;
    }

    // Проверяем, выгоднее ли перевести, чем отбиваться.
    private boolean isTransferUseful(GameState state,
                                     Player player, Card transfer) {

        Suit trump = state.getTrumpSuit();

        List<Card> hand = new ArrayList<>(player.getHand()); // созд копия списка карт игрока

        Comparator<Card> order = CardOrder.byStrength(trump);

        boolean usesTrump = false;

        // Пробуем мысленно отбить все карты на столе.
        for (TablePair pair : state.getTable()) {

            Card best = null;

            for (Card card : hand) {
                if (card.beats(pair.attack(), trump)) {
                    if (best == null || order.compare(card, best) < 0) {
                        best = card;
                    }
                }
            }

            // Если отбиться нечем, выгоднее перевести.
            if (best == null) {
                return true;
            }

            // Запоминаем, пришлось ли использовать козырь.
            if (best.suit() == trump) {
                usesTrump = true;
            }

            hand.remove(best);//удаление использованной карты из временного списка
        }

        // Переводим, если это позволяет сохранить козырь.
        return usesTrump && transfer.suit() != trump;
    }

}
