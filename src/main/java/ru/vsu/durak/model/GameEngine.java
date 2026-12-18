package ru.vsu.durak.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Правила партии. Здесь нет вывода в консоль и работы с графикой. */
public class GameEngine {
    private final GameState state;
    private final List<GameEvent> events = new ArrayList<>();

    /**
     * Создаёт движок для состояния партии.
     *
     * @param state состояние партии
     */
    public GameEngine(GameState state) {
        this.state = Objects.requireNonNull(state);
    }

    /**
     * Возвращает состояние партии.
     *
     * @return состояние партии
     */
    public GameState getState() {
        return state;
    }

    /**
     * Возвращает журнал выполненных действий.
     *
     * @return неизменяемая копия журнала
     */
    public List<GameEvent> getEvents() {
        return List.copyOf(events);
    }

    /**
     * Выполняет атаку; при неверном ходе выбрасывает исключение.
     *
     * @param playerIndex номер атакующего игрока
     * @param card        карта атаки
     * @return событие атаки
     * @throws IllegalArgumentException если ход недопустим
     */

    public GameEvent attack(int playerIndex, Card card) {

        // Проверяем, не закончилась ли игра.
        checkGameIsRunning();

        // Получаем атакующего игрока.
        Player player = playerAt(playerIndex);

        if (card == null) {
            throw new IllegalArgumentException("Карта не указана");
        }

        if (state.isOut(playerIndex)) {
            throw new IllegalArgumentException("Игрок уже вышел");
        }

        if (playerIndex == state.getDefenderIndex()) {
            throw new IllegalArgumentException("Защищающийся не может атаковать");
        }

        // Получаем карты на столе.
        List<TablePair> table = state.getTable();

        // Первым ходит только назначенный атакующий.
        if (table.isEmpty()) {
            if (playerIndex != state.getAttackerIndex()) {
                throw new IllegalArgumentException("Первым ходит назначенный атакующий");
            }
        }

        // Проверяем наличие карты у игрока.
        if (!player.getHand().contains(card)) {
            throw new IllegalArgumentException("Такой карты нет на руке");
        }

        // Если стол не пустой, проверяем правила подкидывания.
        if (!table.isEmpty()) {
            checkExtraAttack(card, table);
        }

        // Выполняем атаку.
        state.putAttack(playerIndex, card);

        // Создаём событие для журнала.
        GameEvent event = new GameEvent(
                GameEvent.Type.ATTACK,
                playerIndex,
                card,
                state.getTable().size() - 1
        );

        events.add(event);

        return event;
    }

    // Проверка правил подкидывания.
    private void checkExtraAttack(Card card, List<TablePair> table) {

        if (table.size() >= state.getAttackLimit()) {
            throw new IllegalArgumentException("Превышен лимит карт для атаки");
        }

        for (TablePair pair : table) {

            // Сравниваем с атакующей картой.
            if (card.rank() == pair.attack().rank()) {
                return;
            }

            // Получаем карту защиты.
            Card defense = pair.defense();

            // Сравниваем с картой защиты.
            if (defense != null) {
                if (card.rank() == defense.rank()) {
                    return;
                }
            }
        }

        throw new IllegalArgumentException(
                "Подкидывать можно только совпадающее достоинство");
    }


    /**
     * Отбивает конкретную атакующую карту.
     *
     * @param playerIndex номер защитника
     * @param card        карта защиты
     * @param pairIndex   номер пары на столе
     * @return событие защиты
     * @throws IllegalArgumentException если ход недопустим
     */

    public GameEvent defend(int playerIndex, Card card, int pairIndex) {

        // Проверяем, не закончилась ли игра.
        checkGameIsRunning();

        Player player = playerAt(playerIndex);

        // Проверяем, не решил ли защитник забрать карты.
        if (state.isTaking()) {
            throw new IllegalArgumentException("Защитник уже решил взять карты");
        }

        // Проверяем, указана ли карта.
        if (card == null) {
            throw new IllegalArgumentException("Карта не указана");
        }

        // Отбиваться может только защитник.
        if (playerIndex != state.getDefenderIndex()) {
            throw new IllegalArgumentException("Отбиваться может только защищающийся");
        }

        // Получаем карты на столе.
        List<TablePair> table = state.getTable();

        // Проверяем номер атакующей карты.
        if (pairIndex < 0) {
            throw new IllegalArgumentException("Нет такой атаки на столе");
        }

        if (pairIndex >= table.size()) {
            throw new IllegalArgumentException("Нет такой атаки на столе");
        }

        TablePair pair = table.get(pairIndex);

        // Проверяем, не отбита ли карта.
        if (pair.isDefended()) {
            throw new IllegalArgumentException("Эта карта уже отбита");
        }

        // Проверяем наличие карты в руке.
        if (!player.getHand().contains(card)) {
            throw new IllegalArgumentException("Такой карты нет на руке");
        }

        // Получаем атакующую карту и козырную масть.
        Card attack = pair.attack();
        Suit trump = state.getTrumpSuit();

        // Проверяем, может ли карта побить атаку.
        if (!card.beats(attack, trump)) {
            throw new IllegalArgumentException("Эта карта не бьёт атаку");
        }

        // Выкладываем карту защиты.
        state.putDefense(playerIndex, card, pairIndex);

        // Создаём событие для журнала.
        GameEvent event = new GameEvent(
                GameEvent.Type.DEFEND,
                playerIndex,
                card,
                pairIndex
        );

        events.add(event);

        return event;
    }


    /**
     * Переводит неотбитую атаку картой того же достоинства.
     *
     * @param playerIndex номер защитника
     * @param card        карта перевода
     * @return событие перевода
     * @throws IllegalArgumentException если перевод недопустим
     */

    public GameEvent transfer(int playerIndex, Card card) {

        // Проверяем возможность перевода.
        checkGameIsRunning();
        Player player = playerAt(playerIndex);
        checkTransfer(playerIndex, card);

        // Проверяем наличие карты у игрока.
        if (!player.getHand().contains(card)) {
            throw new IllegalArgumentException("Такой карты нет на руке");
        }

        // Получаем следующего защитника.
        int nextDefender = state.nextActiveAfter(playerIndex);
        Player nextPlayer = state.getPlayers().get(nextDefender);

        // Количество карт после перевода.
        int attackCount = state.getTable().size() + 1;

        // Проверяем количество карт следующего игрока.
        if (attackCount > nextPlayer.getCardCount()) {
            throw new IllegalArgumentException(
                    "У следующего игрока мало карт для перевода");
        }

        // Проверяем максимальное количество атак.
        if (attackCount > GameState.MAX_ATTACK_CARDS) {
            throw new IllegalArgumentException(
                    "У следующего игрока мало карт для перевода");
        }

        // Выполняем перевод.
        state.putTransfer(playerIndex, card);

        // Получаем индекс новой карты на столе.
        int pairIndex = state.getTable().size() - 1;

        // Записываем событие.
        GameEvent event = new GameEvent(
                GameEvent.Type.TRANSFER,
                playerIndex,
                card,
                pairIndex
        );

        events.add(event);

        return event;
    }


    /**
     * Переводит показом козыря того же достоинства, не выкладывая его.
     *
     * @param playerIndex номер защитника
     * @param card        показываемый козырь
     * @return событие показа козыря
     * @throws IllegalArgumentException если перевод недопустим
     */
    public GameEvent transferByShowingTrump(int playerIndex, Card card) {

        checkGameIsRunning();
        checkTransfer(playerIndex, card);

        // Проверяем, открыт ли козырь.
        if (!state.isTrumpOpen()) {
            throw new IllegalArgumentException("Козырь закрыт");
        }

        // Проверяем масть карты.
        if (card.suit() != state.getTrumpSuit()) {
            throw new IllegalArgumentException("Нужна козырная карта");
        }

        Player player = playerAt(playerIndex);

        // Проверяем наличие карты.
        if (!player.getHand().contains(card)) {
            throw new IllegalArgumentException("Карты нет на руке");
        }

        // Проверяем, не показывали ли эту карту ранее.
        if (state.wasTrumpShown(card)) {
            throw new IllegalArgumentException("Карта уже показана");
        }

        int next = state.nextActiveAfter(playerIndex);
        Player nextPlayer = state.getPlayers().get(next);

        int attackCount = state.getTable().size();

        if (attackCount > nextPlayer.getCardCount()) {
            throw new IllegalArgumentException("У следующего игрока мало карт");
        }

        state.putTrumpTransfer(playerIndex, card);

        GameEvent event = new GameEvent(
                GameEvent.Type.SHOW_TRUMP,
                playerIndex, card, -1
        );

        events.add(event);
        return event;
    }

    /**
     * Защищающийся объявляет «Беру». После этого можно подкинуть ещё карты.
     *
     * @param playerIndex номер защитника
     * @return событие объявления взятия
     * @throws IllegalArgumentException если действие недопустимо
     */
    public GameEvent take(int playerIndex) {

        checkGameIsRunning();
        playerAt(playerIndex);

        // Взять карты может только защитник.
        if (state.getDefenderIndex() != playerIndex) {
            throw new IllegalArgumentException(
                    "Взять может только защищающийся");
        }

        if (state.getTable().isEmpty()) {
            throw new IllegalArgumentException("На столе нет карт");
        }

        if (state.isTaking()) {
            throw new IllegalArgumentException("Взятие уже объявлено");
        }

        state.startTaking();

        GameEvent event = new GameEvent(
                GameEvent.Type.TAKE,
                playerIndex, null, -1
        );

        events.add(event);
        return event;
    }

    /**
     * Завершает раунд: карты уходят в отбой или к взявшему, затем идёт добор.
     *
     * @return событие завершения раунда
     * @throws IllegalArgumentException если действие недопустимо
     */
    public GameEvent finishRound() {

        checkGameIsRunning();

        List<TablePair> table = state.getTable();

        if (table.isEmpty()) {
            throw new IllegalArgumentException("Раунд ещё не начался");
        }

        // Если защитник не берёт карты,
        // проверяем, все ли карты отбиты.
        if (!state.isTaking()) {

            for (TablePair pair : table) {
                if (!pair.isDefended()) {
                    throw new IllegalArgumentException(
                            "Есть неотбитые карты");
                }
            }
        }

        boolean took = state.isTaking();
        int defender = state.getDefenderIndex();

        // Завершаем раунд и выполняем добор.
        state.completeRound();

        GameEvent.Type type;

        if (took) {
            type = GameEvent.Type.PICKUP;
        } else {
            type = GameEvent.Type.BITO;
        }

        GameEvent event = new GameEvent(
                type, defender, null, -1
        );

        events.add(event);

        // Проверяем завершение всей игры.
        if (state.isFinished()) {

            int loser = state.getLoserIndex();

            GameEvent endEvent = new GameEvent(
                    GameEvent.Type.GAME_OVER,
                    loser, null, -1
            );

            events.add(endEvent);
        }

        return event;
    }

    private void checkTransfer(int playerIndex, Card card) {

        playerAt(playerIndex);

        // Проверяем, разрешён ли перевод в этом раунде.
        if (!state.isTransferAllowed()) {
            throw new IllegalArgumentException(
                    "В первом кону перевод запрещён");
        }

        // Нельзя переводить после объявления взятия.
        if (state.isTaking()) {
            throw new IllegalArgumentException(
                    "Защитник решил взять карты");
        }

        if (card == null) {
            throw new IllegalArgumentException("Карта не указана");
        }

        // Переводить может только защитник.
        if (playerIndex != state.getDefenderIndex()) {
            throw new IllegalArgumentException(
                    "Перевести может только защищающийся");
        }

        List<TablePair> table = state.getTable();

        if (table.isEmpty()) {
            throw new IllegalArgumentException("Нечего переводить");
        }

        // Проверяем все карты на столе.
        for (TablePair pair : table) {

            if (pair.isDefended()) {
                throw new IllegalArgumentException(
                        "После начала отбоя перевод запрещён");
            }

            Card attack = pair.attack();

            if (attack.rank() != card.rank()) {
                throw new IllegalArgumentException(
                        "Для перевода нужно то же достоинство");
            }
        }
    }


    private void checkGameIsRunning() {

        if (state.isFinished()) {
            throw new IllegalArgumentException("Партия уже закончилась");
        }
    }

    private Player playerAt(int index) {

        if (index < 0) {
            throw new IllegalArgumentException("Нет такого игрока");
        }

        if (index >= state.getPlayers().size()) {
            throw new IllegalArgumentException("Нет такого игрока");
        }

        return state.getPlayers().get(index);
    }
}