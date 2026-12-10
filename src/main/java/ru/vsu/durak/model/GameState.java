
package ru.vsu.durak.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Состояние игровой партии. */
public class GameState {

    /** Количество карт после добора. */
    public static final int HAND_SIZE = 6;

    /** Максимальное количество атакующих карт. */
    public static final int MAX_ATTACK_CARDS = 6;

    private final List<Player> players = new ArrayList<>();
    private final Deque<Card> stock;
    private final Card trumpCard;

    private final List<TablePair> table = new ArrayList<>();
    private final List<Card> discardPile = new ArrayList<>();
    private final Set<Integer> outPlayers = new HashSet<>();
    private final Set<Card> shownTrumps = new HashSet<>();

    private final boolean firstRoundTransferAllowed;
    private boolean transfersDisabled;
    private final long seed;

    private int attackerIndex;
    private int defenderIndex;
    private int roundLeaderIndex;
    private int attackLimit;
    private int roundNumber = 1;

    private boolean taking;
    private boolean finished;
    private int loserIndex = -1;

    /** Создание обычной партии. */
    public GameState(List<String> playerNames, long seed) {
        this(playerNames, seed, false);
    }

    /** Создание партии с настройкой первого раунда. */
    public GameState(List<String> playerNames, long seed,
                     boolean firstRoundTransferAllowed) {

        this.firstRoundTransferAllowed = firstRoundTransferAllowed;
        this.seed = seed;

        checkPlayerNames(playerNames);

        // Создаём игроков.
        for (String name : playerNames) {
            players.add(new Player(name));
        }

        // Перемешиваем колоду.
        Random random = new Random(seed);
        stock = new ArrayDeque<>(Deck.shuffle(random));

        // Нижняя карта становится козырем.
        trumpCard = stock.peekLast();

        dealCards();

        // Определяем первого атакующего.
        attackerIndex = findFirstPlayer();
        defenderIndex = nextActiveAfter(attackerIndex);
        roundLeaderIndex = attackerIndex;
    }

    // Проверяем имена игроков.
    private void checkPlayerNames(List<String> names) {

        if (names == null) {
            throw new IllegalArgumentException("Нет игроков");
        }

        if (names.size() < 2 || names.size() > 4) {
            throw new IllegalArgumentException(
                    "Нужно от 2 до 4 игроков");
        }

        Set<String> usedNames = new HashSet<>();

        for (String name : names) {

            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException(
                        "Имя не должно быть пустым");
            }

            if (usedNames.contains(name)) {
                throw new IllegalArgumentException(
                        "Имена должны быть разными");
            }

            usedNames.add(name);
        }
    }

    // Раздаём каждому игроку по шесть карт.
    private void dealCards() {

        for (int round = 0; round < HAND_SIZE; round++) {
            for (Player player : players) {
                Card card = stock.removeFirst();
                player.addCard(card);
            }
        }
    }

    // Ищем игрока с самым слабым козырем.
    private int findFirstPlayer() {

        int firstPlayer = 0;
        int lowestTrump = Integer.MAX_VALUE;

        for (int i = 0; i < players.size(); i++) {

            Player player = players.get(i);

            for (Card card : player.getHand()) {

                if (card.suit() == trumpCard.suit()) {

                    int strength = card.rank().strength();

                    if (strength < lowestTrump) {
                        lowestTrump = strength;
                        firstPlayer = i;
                    }
                }
            }
        }

        return firstPlayer;
    }

    /** Возвращает список игроков. */
    public List<Player> getPlayers() {
        return List.copyOf(players);
    }

    /** Возвращает оставшиеся карты колоды. */
    public List<Card> getStockCards() {
        return List.copyOf(stock);
    }

    /** Возвращает размер колоды. */
    public int getStockSize() {
        return stock.size();
    }

    /** Возвращает козырную карту. */
    public Card getTrumpCard() {
        return trumpCard;
    }

    /** Возвращает козырную масть. */
    public Suit getTrumpSuit() {
        return trumpCard.suit();
    }

    /** Возвращает индекс атакующего. */
    public int getAttackerIndex() {
        return attackerIndex;
    }

    /** Возвращает индекс защитника. */
    public int getDefenderIndex() {
        return defenderIndex;
    }

    /** Возвращает карты на столе. */
    public List<TablePair> getTable() {
        return List.copyOf(table);
    }

    /** Возвращает лимит атак. */
    public int getAttackLimit() {
        return attackLimit;
    }

    /** Возвращает номер раунда. */
    public int getRoundNumber() {
        return roundNumber;
    }

    /** Возвращает карты в отбое. */
    public List<Card> getDiscardPile() {
        return List.copyOf(discardPile);
    }

    /** Решил ли защитник взять карты. */
    public boolean isTaking() {
        return taking;
    }

    /** Завершена ли партия. */
    public boolean isFinished() {
        return finished;
    }

    /** Возвращает индекс проигравшего. */
    public int getLoserIndex() {
        return loserIndex;
    }

    /** Проверяет, вышел ли игрок из партии. */
    public boolean isOut(int index) {
        return outPlayers.contains(index);
    }

    /** Проверяет разрешение перевода. */
    public boolean isTransferAllowed() {

        if (transfersDisabled) {
            return false;
        }

        if (firstRoundTransferAllowed) {
            return true;
        }

        return roundNumber > 1;

    }
    /** Отключает переводы на всю партию. */
    public void disableTransfers() {
        if (roundNumber != 1 || !table.isEmpty()) {
            throw new IllegalStateException("Партия уже началась");
        }

        transfersDisabled = true;
    }

    /** Проверяет, отключены ли переводы. */
    public boolean isTransfersDisabled() {
        return transfersDisabled;
    }

    /** Проверяет, открыт ли козырь. */
    public boolean isTrumpOpen() {
        return !stock.isEmpty();
    }

    /** Проверяет, показывали ли козырь. */
    public boolean wasTrumpShown(Card card) {
        return shownTrumps.contains(card);
    }

    // Перевод показом козыря.
    void putTrumpTransfer(int playerIndex, Card card) {

        shownTrumps.add(card);
        moveDefenseToNext(playerIndex);
    }

    // Выкладываем атакующую карту.
    void putAttack(int playerIndex, Card card) {

        if (table.isEmpty()) {
            updateAttackLimit();
        }

        Player player = players.get(playerIndex);

        player.removeCard(card);
        table.add(new TablePair(card, null));
    }

    // Выкладываем карту защиты.
    void putDefense(int playerIndex, Card card, int pairIndex) {

        Player player = players.get(playerIndex);
        player.removeCard(card);

        TablePair pair = table.get(pairIndex);
        Card attack = pair.attack();

        table.set(pairIndex, new TablePair(attack, card));
    }

    // Выполняем обычный перевод.
    void putTransfer(int playerIndex, Card card) {

        Player player = players.get(playerIndex);
        player.removeCard(card);

        table.add(new TablePair(card, null));
        moveDefenseToNext(playerIndex);
    }

    // Ищем следующего активного игрока.
    int nextActiveAfter(int index) {

        int next = (index + 1) % players.size();

        while (outPlayers.contains(next)) {
            next = (next + 1) % players.size();
        }

        return next;
    }

    // Объявляем взятие карт.
    void startTaking() {
        taking = true;
    }

    // Завершаем текущий раунд.
    void completeRound() {

        int oldDefender = defenderIndex;
        boolean pickedUp = taking;

        moveTableCards(oldDefender, pickedUp);

        table.clear();
        shownTrumps.clear();

        drawCards(oldDefender);
        updateOutPlayers();

        int activeCount = players.size() - outPlayers.size();

        if (activeCount <= 1) {
            finishGame(activeCount);
        } else {
            startNextRound(oldDefender, pickedUp);
        }

        attackLimit = 0;
        taking = false;
        roundNumber++;
    }

    // Переносим карты со стола.
    private void moveTableCards(int defender, boolean pickedUp) {

        Player player = players.get(defender);

        for (TablePair pair : table) {

            Card attack = pair.attack();
            Card defense = pair.defense();

            if (pickedUp) {

                player.addCard(attack);

                if (defense != null) {
                    player.addCard(defense);
                }

            } else {

                discardPile.add(attack);

                if (defense != null) {
                    discardPile.add(defense);
                }
            }
        }
    }

    // Добор карт всеми игроками.
    private void drawCards(int oldDefender) {

        int current = roundLeaderIndex;

        // Сначала добирают остальные игроки по кругу.
        for (int i = 0; i < players.size(); i++) {

            if (current != oldDefender && !isOut(current)) {
                drawToSix(current);
            }

            current = (current + 1) % players.size();
        }

        // Защитник добирает последним.
        if (!isOut(oldDefender)) {
            drawToSix(oldDefender);
        }
    }

    // Добираем карты до шести.
    private void drawToSix(int playerIndex) {

        Player player = players.get(playerIndex);

        while (player.getCardCount() < HAND_SIZE
                && !stock.isEmpty()) {

            Card card = stock.removeFirst();
            player.addCard(card);
        }
    }

    // Определяем игроков, которые вышли из партии.
    private void updateOutPlayers() {

        if (!stock.isEmpty()) {
            return;
        }

        for (int i = 0; i < players.size(); i++) {

            Player player = players.get(i);

            if (player.getCardCount() == 0) {
                outPlayers.add(i);
            }
        }
    }

    // Завершаем игру и определяем проигравшего.
    private void finishGame(int activeCount) {

        finished = true;

        if (activeCount == 1) {

            for (int i = 0; i < players.size(); i++) {

                if (!isOut(i)) {
                    loserIndex = i;
                }
            }
        }
    }

    // Назначаем игроков следующего раунда.
    private void startNextRound(int oldDefender,
                                boolean pickedUp) {

        int nextAttacker;

        if (pickedUp || isOut(oldDefender)) {
            nextAttacker = nextActiveAfter(oldDefender);
        } else {
            nextAttacker = oldDefender;
        }

        attackerIndex = nextAttacker;
        defenderIndex = nextActiveAfter(nextAttacker);
        roundLeaderIndex = nextAttacker;
    }

    // Передаём защиту следующему игроку.
    private void moveDefenseToNext(int oldDefender) {

        attackerIndex = oldDefender;
        defenderIndex = nextActiveAfter(oldDefender);

        updateAttackLimit();
    }

    // Определяем допустимое количество атак.
    private void updateAttackLimit() {

        Player defender = players.get(defenderIndex);

        attackLimit = Math.min(
                MAX_ATTACK_CARDS,
                defender.getCardCount()
        );
    }
    /** Возвращает начальное число генератора. */
    public long getSeed() {
        return seed;
    }

    /** Возвращает настройку перевода в первом раунде. */
    public boolean isFirstRoundTransferAllowed() {
        return firstRoundTransferAllowed;
    }
}
