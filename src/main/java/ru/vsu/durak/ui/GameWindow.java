package ru.vsu.durak.ui;

import ru.vsu.durak.model.*;
import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** Простой графический интерфейс игры. */
public class GameWindow extends JFrame {
    private GameState state;
    private GameEngine engine;
    private final BotStrategy bot = new TransferBot();
    private final JTextArea info = new JTextArea(6, 40);
    private final JTextArea log = new JTextArea(8, 40);
    private final Color green = new Color(24, 76, 55);
    private final Color gold = new Color(232, 202, 138);
    private final Color cream = new Color(250, 246, 232);
    private final JPanel hands = new JPanel();
    private final JPanel table = new JPanel(new FlowLayout());
    private Card selectedCard;
    private int selectedPair = -1;
    private final JComboBox<Integer> count = new JComboBox<>(new Integer[]{2, 3, 4});
    private final JCheckBox watching = new JCheckBox("Только боты", true);
    private final JCheckBox reveal = new JCheckBox("Показать карты ботов", true);
    private final JTextField seed = new JTextField("42", 8);
    private final Timer timer;
    private boolean watchGame;
    private GameEngine originalEngine;
    private String originalLog;
    private int replayStep;
    private final Timer replayTimer;
    private final JLabel replayStatus = new JLabel("Повтор выключен");

    public GameWindow() {
        super("Переводной дурак");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 820);
        setMinimumSize(new Dimension(850, 700));
        setLocationRelativeTo(null);
        info.setEditable(false);
        log.setEditable(false);
        info.setBackground(green);
        info.setForeground(Color.WHITE);
        info.setFont(new Font("Dialog", Font.PLAIN, 14));
        info.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        log.setBackground(new Color(239, 243, 237));
        log.setFont(new Font("Dialog", Font.PLAIN, 13));
        log.setMargin(new java.awt.Insets(8, 8, 8, 8));
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        hands.setBackground(green);
        table.setBackground(green);

        JPanel settings = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        settings.setBackground(cream);
        watching.setOpaque(false);
        reveal.setOpaque(false);
        settings.add(new JLabel("Игроки:"));
        settings.add(count);
        settings.add(watching);
        settings.add(reveal);
        settings.add(new JLabel("Seed:"));
        settings.add(seed);
        settings.add(button("Новая игра", () -> newGame()));
        settings.add(button("Сохранить", () -> saveGame()));
        settings.add(button("Загрузить", () -> loadGame()));
        settings.add(button("Повтор партии", () -> startReplay()));

        // Стол в центре, карты игроков снизу, журнал справа.
        JPanel center = new JPanel(new BorderLayout(12, 8));
        center.setBackground(green);
        center.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        center.add(info, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(table,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setBorder(BorderFactory.createLineBorder(gold));
        center.add(panel("ИГРОВОЙ СТОЛ", tableScroll), BorderLayout.CENTER);
        JScrollPane handsScroll = new JScrollPane(hands);
        handsScroll.setPreferredSize(new Dimension(700, 400));
        handsScroll.setBorder(BorderFactory.createEmptyBorder());
        center.add(handsScroll, BorderLayout.SOUTH);
        JScrollPane journal = new JScrollPane(log);
        journal.setPreferredSize(new Dimension(265, 400));
        center.add(panel("ЖУРНАЛ ПАРТИИ", journal), BorderLayout.EAST);

        JPanel actions = new JPanel(new GridLayout(2, 4, 6, 6));
        actions.setBackground(green);
        actions.setBorder(BorderFactory.createEmptyBorder(6, 12, 12, 12));
        actions.add(button("Ход", () -> humanMove("Ход")));
        actions.add(button("Отбить", () -> humanMove("Отбить")));
        actions.add(button("Перевести", () -> humanMove("Перевести")));
        actions.add(button("Показ козыря", () -> humanMove("Показ козыря")));
        actions.add(button("Взять", () -> humanMove("Взять")));
        actions.add(button("Бито", () -> humanMove("Бито")));
        actions.add(button("Шаг бота", () -> botStep()));
        actions.add(button("Старт / пауза", () -> toggleTimer()));

        add(settings, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        JPanel replayControls = new JPanel(new FlowLayout());
        replayControls.add(button("Назад", () -> moveReplay(-1)));
        replayControls.add(button("Вперёд", () -> moveReplay(1)));
        replayControls.add(button("Повтор / пауза", () -> toggleReplay()));
        replayControls.add(button("Выйти из повтора", () -> exitReplay()));
        replayControls.add(replayStatus);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(replayControls, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
        timer = new Timer(700, e -> runBot());
        replayTimer = new Timer(700, e -> moveReplay(1));
        reveal.addActionListener(e -> refresh());
        newGame();
    }

    public boolean hasGame() {
        return state != null;
    }

    // Создаём обычную кнопку и назначаем ей действие.
    private JButton button(String name, Runnable action) {
        JButton button = new JButton(name);
        button.setBackground(gold);
        button.setForeground(new Color(28, 48, 36));
        button.setFont(new Font("Dialog", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(130, 34));
        button.addActionListener(e -> action.run());
        return button;
    }

    private JPanel panel(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(green);
        JLabel label = new JLabel(title);
        label.setForeground(gold);
        label.setFont(new Font("Dialog", Font.BOLD, 13));
        label.setBorder(BorderFactory.createEmptyBorder(4, 2, 6, 2));
        panel.add(label, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void newGame() {
        if (originalEngine != null) return;
        long number;
        try {
            number = Long.parseLong(seed.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Введите целый seed");
            return;
        }
        timer.stop();
        watchGame = watching.isSelected();
        List<String> names = new ArrayList<>();
        int playerCount = (Integer) count.getSelectedItem();
        for (int i = 0; i < playerCount; i++) {
            if (i == 0 && !watchGame) {
                names.add("Вы");
            } else {
                names.add("Бот " + (i + 1));
            }
        }
        state = new GameState(names, number);
        engine = new GameEngine(state);
        log.setText("Новая партия\n");
        refresh();
        timer.start();
    }

    private boolean human(int index) {
        return !watchGame && index == 0 && !state.isOut(0);
    }

    private String name(int index) {
        return state.getPlayers().get(index).getName();
    }

    // Определяем, кто должен действовать сейчас.
    private int currentPlayer() {
        if (!state.getTable().isEmpty() && !state.isTaking()) {
            for (TablePair pair : state.getTable()) {
                if (!pair.isDefended()) {
                    return state.getDefenderIndex();
                }
            }
        }
        return state.getAttackerIndex();
    }

    private void toggleTimer() {
        if (originalEngine != null) return;
        if (timer.isRunning()) {
            timer.stop();
        } else {
            timer.start();
        }
    }

    private void runBot() {
        if (originalEngine != null) return;
        if (state.isFinished()) {
            timer.stop();
            return;
        }
        if (!human(currentPlayer())) {
            botStep();
        }
    }

    // Один ход бота за одно срабатывание таймера.
    private void botStep() {
        if (originalEngine != null) return;
        if (state.isFinished()) return;
        int index = currentPlayer();
        if (human(index)) return;
        try {
            if (index == state.getDefenderIndex()) {
                Card transfer = bot.chooseTransfer(state, index);
                if (transfer != null) {
                    write(engine.transfer(index, transfer));
                } else {
                    defendBot(index);
                }
            } else {
                Card card = bot.chooseAttack(state, index);
                if (card != null) {
                    write(engine.attack(index, card));
                } else {
                    finishRound();
                }
            }
            refresh();
        } catch (IllegalArgumentException | IllegalStateException e) {
            timer.stop();
            log.append("Ошибка: " + e.getMessage() + "\n");
        }
    }

    private void defendBot(int index) {
        List<TablePair> pairs = state.getTable();
        for (int i = 0; i < pairs.size(); i++) {
            TablePair pair = pairs.get(i);
            if (!pair.isDefended()) {
                Card card = bot.chooseDefense(state, index, pair.attack());
                if (card == null) {
                    write(engine.take(index));
                } else {
                    write(engine.defend(index, card, i));
                }
                return;
            }
        }
    }

    private void humanMove(String action) {
        if (originalEngine != null) return;
        if (state.isFinished() || !human(currentPlayer())) return;
        Card card = selectedCard;
        int pair = selectedPair;
        try {
            switch (action) {
                case "Ход": write(engine.attack(0, card)); break;
                case "Отбить": write(engine.defend(0, card, pair)); break;
                case "Перевести": write(engine.transfer(0, card)); break;
                case "Показ козыря": write(engine.transferByShowingTrump(0, card)); break;
                case "Взять": write(engine.take(0)); break;
                case "Бито":
                    if (currentPlayer() != state.getAttackerIndex()) {
                        throw new IllegalArgumentException("Сейчас ход защитника");
                    }
                    finishRound();
                    break;
            }
            refresh();
        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    // Записываем добор отдельно от взятия со стола.
    private void finishRound() {
        int[] before = new int[state.getPlayers().size()];
        for (int i = 0; i < before.length; i++) {
            before[i] = state.getPlayers().get(i).getCardCount();
        }
        if (state.isTaking()) {
            int defender = state.getDefenderIndex();
            for (TablePair pair : state.getTable()) {
                before[defender]++;
                if (pair.defense() != null) before[defender]++;
            }
        }
        write(engine.finishRound());
        for (int i = 0; i < before.length; i++) {
            int drawn = state.getPlayers().get(i).getCardCount() - before[i];
            if (drawn > 0) log.append(name(i) + ": взял карты из колоды (" + drawn + ")\n");
        }
    }

    private void write(GameEvent event) {
        String text;
        switch (event.type()) {
            case ATTACK: text = "ходит"; break;
            case DEFEND: text = "отбивает"; break;
            case TRANSFER: text = "переводит"; break;
            case SHOW_TRUMP: text = "показывает козырь"; break;
            case TAKE: text = "берёт"; break;
            case PICKUP: text = "забрал карты со стола"; break;
            case BITO: text = "бито"; break;
            default: text = "конец игры";
        }
        if (event.card() != null) text += " " + event.card();
        String actor = "Игра";
        if (event.playerIndex() >= 0) {
            actor = name(event.playerIndex());
        }
        log.append(actor + ": " + text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    // Обновляем надписи и списки после каждого действия.
    private void refresh() {
        info.setText("Раунд: " + state.getRoundNumber() + "   Козырь: "
                + state.getTrumpCard() + "   Колода: " + state.getStockSize() + "\n");
        for (int i = 0; i < state.getPlayers().size(); i++) {
            Player player = state.getPlayers().get(i);
            info.append(player.getName() + ": " + player.getCardCount() + " карт");

            info.append("\n");
        }
        if (state.isFinished()) {
            if (state.getLoserIndex() < 0) info.append("Ничья");
            else info.append("Проиграл: " + name(state.getLoserIndex()));
        } else {
            info.append("Сейчас ходит: " + name(currentPlayer()));
        }
        // После хода заново создаём кнопки карт.
        selectedCard = null;
        selectedPair = -1;
        hands.removeAll();
        hands.setLayout(new GridLayout(state.getPlayers().size(), 1, 0, 4));

        for (int i = 0; i < state.getPlayers().size(); i++) {
            Player player = state.getPlayers().get(i);
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            row.setBackground(new Color(33, 88, 65));
            JLabel label = new JLabel(player.getName() + ": " + player.getCardCount());
            label.setPreferredSize(new Dimension(100, 26));
            label.setFont(new Font("Dialog", Font.BOLD, 13));
            label.setForeground(Color.WHITE);
            row.add(label);

            boolean ownHand = !watchGame && i == 0;
            for (Card card : player.getHand()) {
                JButton cardButton;
                if (ownHand || ((watchGame || originalEngine != null) && reveal.isSelected())) {
                    cardButton = cardButton(card);
                } else {
                    cardButton = new JButton("◆");
                    cardButton.setPreferredSize(new Dimension(58, 76));
                    cardButton.setBackground(new Color(40, 70, 120));
                    cardButton.setBorder(BorderFactory.createLineBorder(cream, 2));
                    cardButton.setFocusPainted(false);
                    cardButton.setForeground(Color.WHITE);
                }
                if (ownHand) {
                    cardButton.addActionListener(e -> {
                        selectedCard = card;
                        for (java.awt.Component component : row.getComponents()) {
                            if (component instanceof JButton) {
                                component.setBackground(cream);
                            }
                        }
                        cardButton.setBackground(gold);
                    });
                }
                row.add(cardButton);
            }
            JScrollPane rowScroll = new JScrollPane(row,
                    JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            rowScroll.setBorder(BorderFactory.createEmptyBorder());
            hands.add(rowScroll);
        }

        table.removeAll();
        for (int i = 0; i < state.getTable().size(); i++) {
            TablePair pair = state.getTable().get(i);
            int index = i;
            JPanel cards = new JPanel(new GridLayout(2, 1, 0, 3));
            cards.setBackground(green);
            cards.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
            JButton attack = cardButton(pair.attack());
            attack.addActionListener(e -> {
                selectedPair = index;
                for (java.awt.Component component : table.getComponents()) {
                    JPanel pairPanel = (JPanel) component;
                    pairPanel.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
                }
                cards.setBorder(BorderFactory.createLineBorder(gold, 3));
            });
            cards.add(attack);
            if (pair.defense() != null) {
                cards.add(cardButton(pair.defense()));
            } else {
                JLabel empty = new JLabel("Не отбита", SwingConstants.CENTER);
                empty.setForeground(Color.WHITE);
                cards.add(empty);
            }
            table.add(cards);
        }
        hands.revalidate();
        table.revalidate();
        hands.repaint();
        table.repaint();
    }

    // Карта — обычная белая кнопка Swing.
    private JButton cardButton(Card card) {
        JButton button = new JButton(card.toString());
        button.setPreferredSize(new Dimension(58, 76));
        button.setFont(new Font("Dialog", Font.BOLD, 20));
        button.setBackground(cream);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setMargin(new java.awt.Insets(2, 2, 2, 2));
        button.setBorder(BorderFactory.createLineBorder(new Color(185, 177, 155)));
        button.setForeground(Color.BLACK);
        if (card.suit() == Suit.HEARTS || card.suit() == Suit.DIAMONDS) {
            button.setForeground(new Color(176, 35, 48));
        }
        return button;
    }

    // Сохраняем текущую партию, но не кадр повтора.
    private void saveGame() {
        if (originalEngine != null) return;
        try {
            new GameStorage().save(engine, "save.json");
            log.append("Партия сохранена\n");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    private void loadGame() {
        if (originalEngine != null) return;
        try {
            GameEngine loaded = new GameStorage().load("save.json");
            timer.stop();
            engine = loaded;
            state = engine.getState();
            watchGame = !name(0).equals("Вы");
            watching.setSelected(watchGame);
            count.setSelectedItem(state.getPlayers().size());
            seed.setText(Long.toString(state.getSeed()));
            log.setText("");
            for (GameEvent event : engine.getEvents()) write(event);
            log.append("Партия загружена\n");
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    // Запоминаем исходную партию и показываем начальную раздачу.
    private void startReplay() {
        if (originalEngine != null) return;
        timer.stop();
        originalEngine = engine;
        originalLog = log.getText();
        replayStep = 0;
        showReplay();
        if (originalEngine != null && !originalEngine.getEvents().isEmpty()) {
            replayTimer.start();
        }
    }

    // Перемещаемся на одно событие вперёд или назад.
    private void moveReplay(int direction) {
        if (originalEngine == null) return;
        int total = originalEngine.getEvents().size();
        replayStep = replayStep + direction;
        if (replayStep < 0) replayStep = 0;
        if (replayStep >= total) {
            replayStep = total;
            replayTimer.stop();
        }
        showReplay();
    }

    // Восстанавливаем состояние на выбранном шаге.
    private void showReplay() {
        try {
            GameReplay replay = new GameReplay();
            engine = replay.replay(originalEngine, replayStep);
            state = engine.getState();
            log.setText("");
            for (GameEvent event : engine.getEvents()) write(event);
            replayStatus.setText("Событие " + replayStep + " / "
                    + originalEngine.getEvents().size());
            refresh();
        } catch (Exception e) {
            exitReplay();
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    private void toggleReplay() {
        if (originalEngine == null) return;
        if (replayTimer.isRunning()) {
            replayTimer.stop();
        } else {
            if (replayStep < originalEngine.getEvents().size()) {
                replayTimer.start();
            }
        }
    }

    // Возвращаем настоящую партию. Она остаётся на паузе.
    private void exitReplay() {
        if (originalEngine == null) return;
        replayTimer.stop();
        engine = originalEngine;
        state = engine.getState();
        originalEngine = null;
        log.setText(originalLog);
        replayStatus.setText("Повтор выключен");
        refresh();
    }
}
