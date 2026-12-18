
package ru.vsu.durak.model;

import java.util.List;
import java.util.Objects;

/** Автоматическая игра между ботами. */
public class BotGame {

    private final GameState state;
    private final GameEngine engine;
    private final List<BotStrategy> strategies;

    /**
     * Создаёт партию ботов.
     *
     * @param playerNames имена игроков
     * @param strategies стратегии ботов в порядке игроков
     * @param seed число для перемешивания колоды
     * @throws IllegalArgumentException если игроки или стратегии заданы неверно
     */
    public BotGame(List<String> playerNames,
                   List<BotStrategy> strategies, long seed) {

        Objects.requireNonNull(strategies);

        if (playerNames == null) {
            throw new IllegalArgumentException("Нет игроков");
        }

        if (strategies.size() != playerNames.size()) {
            throw new IllegalArgumentException(
                    "На каждого игрока нужна одна стратегия");
        }

        for (BotStrategy strategy : strategies) {
            if (strategy == null) {
                throw new IllegalArgumentException("Нет стратегии");
            }
        }

        this.state = new GameState(playerNames, seed);
        this.engine = new GameEngine(state);
        this.strategies = List.copyOf(strategies);
    }

    /**
     * Возвращает состояние игры.
     *
     * @return текущее состояние партии
     */
    public GameState getState() {
        return state;
    }

    /**
     * Возвращает журнал действий.
     *
     * @return список событий партии
     */
    public List<GameEvent> getEvents() {
        return engine.getEvents();
    }

    /**
     * Проводит один раунд между ботами.
     *
     * @throws IllegalStateException если партия закончилась или бот не смог начать атаку
     */
    public void playRound() {

        if (state.isFinished()) {
            throw new IllegalStateException("Партия завершена");
        }

        startAttack();

        while (true) {

            // Защитник решил забрать карты.
            if (state.isTaking()) {
                if (!extraAttack()) {
                    break;
                }
                continue;
            }

            // Пробуем перевести атаку.
            if (tryTransfer()) {
                continue;
            }

            // Пробуем отбить все карты.
            if (!defendCards()) {
                continue;
            }

            // Пробуем подкинуть ещё карту.
            if (!extraAttack()) {
                break;
            }
        }

        engine.finishRound();
    }

    // Первый ход атакующего.
    private void startAttack() {

        int attacker = state.getAttackerIndex();
        BotStrategy bot = strategies.get(attacker);

        Card card = bot.chooseAttack(state, attacker);

        if (card == null) {
            throw new IllegalStateException(
                    "Бот не смог начать атаку");
        }

        engine.attack(attacker, card);
    }

    // Попытка перевести атаку.
    private boolean tryTransfer() {

        int defender = state.getDefenderIndex();
        BotStrategy bot = strategies.get(defender);

        Card card = bot.chooseTransfer(state, defender);

        if (card == null) {
            return false;
        }

        engine.transfer(defender, card);
        return true;
    }

    // Попытка отбить все карты на столе.
    private boolean defendCards() {

        int defender = state.getDefenderIndex();
        BotStrategy bot = strategies.get(defender);

        for (int i = 0; i < state.getTable().size(); i++) {

            TablePair pair = state.getTable().get(i);

            // Пропускаем уже отбитую карту.
            if (pair.isDefended()) {
                continue;
            }

            Card attack = pair.attack();
            Card defense = bot.chooseDefense(
                    state, defender, attack);

            // Если отбиться нечем — берём карты.
            if (defense == null) {
                engine.take(defender);
                return false;
            }

            engine.defend(defender, defense, i);
        }

        return true;
    }

    // Попытка подкинуть дополнительную карту.
    private boolean extraAttack() {

        int attacker = state.getAttackerIndex();
        BotStrategy bot = strategies.get(attacker);

        Card card = bot.chooseAttack(state, attacker);

        if (card == null) {
            return false;
        }

        engine.attack(attacker, card);
        return true;
    }

    /**
     * Проводит партию до завершения.
     *
     * @throws IllegalStateException если игра не завершилась за 1000 раундов
     */
    public void play() {

        int rounds = 0;

        while (!state.isFinished() && rounds < 1000) {
            playRound();
            rounds++;
        }

        if (!state.isFinished()) {
            throw new IllegalStateException(
                    "Слишком много раундов");
        }
    }
}
