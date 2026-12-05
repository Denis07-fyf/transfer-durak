package ru.vsu.durak;

import org.junit.jupiter.api.Test;
import ru.vsu.durak.model.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Граничные ситуации, предусмотренные заданием. */
class RuleBoundaryTest {
    // Ищем воспроизводимую раздачу с нужной парой карт.
    private GameState transferPosition(boolean trump, boolean defended) {
        for (long seed = 0; seed < 2000; seed++) {
            GameState s = new GameState(List.of("А", "Б"), seed, true);
            int a = s.getAttackerIndex(), d = s.getDefenderIndex();
            for (Card attack : s.getPlayers().get(a).getHand()) {
                List<Card> hand = s.getPlayers().get(d).getHand();
                if (hand.stream().noneMatch(c -> c.rank() == attack.rank()
                        && (c.suit() == s.getTrumpSuit()) == trump)) continue;
                Card defense = hand.stream().filter(c -> c.rank() != attack.rank()
                        && c.beats(attack, s.getTrumpSuit())).findFirst().orElse(null);
                if (defended && defense == null) continue;
                GameEngine e = new GameEngine(s);
                e.attack(a, attack);
                if (defended) e.defend(d, defense, 0);
                return s;
            }
        }
        throw new AssertionError("Нет подходящей раздачи");
    }
    private Card matching(GameState s, boolean trump) {
        return s.getPlayers().get(s.getDefenderIndex()).getHand().stream()
                .filter(c -> c.rank() == s.getTable().getFirst().attack().rank()
                        && (c.suit() == s.getTrumpSuit()) == trump)
                .findFirst().orElseThrow();
    }
    @Test void shownTrumpStaysInHand() {
        GameState s = transferPosition(true, false);
        int d = s.getDefenderIndex();
        Card card = matching(s, true);
        GameEvent event = new GameEngine(s).transferByShowingTrump(d, card);
        assertEquals(GameEvent.Type.SHOW_TRUMP, event.type());
        assertEquals(1, s.getTable().size());
        assertTrue(s.getPlayers().get(d).getHand().contains(card));
        assertTrue(s.wasTrumpShown(card));
        assertEquals(d, s.getAttackerIndex());
    }
    @Test void nonTrumpCannotBeShown() {
        GameState s = transferPosition(false, false);
        Card card = matching(s, false);
        int d = s.getDefenderIndex();
        assertThrows(IllegalArgumentException.class, () -> new GameEngine(s).transferByShowingTrump(d, card));
        assertEquals(d, s.getDefenderIndex());
    }
    @Test void transferAfterDefenseRejected() {
        GameState s = transferPosition(false, true);
        Card card = matching(s, false);
        assertThrows(IllegalArgumentException.class, () -> new GameEngine(s).transfer(s.getDefenderIndex(), card));
        assertTrue(s.getTable().getFirst().isDefended());
    }
    @Test void firstRoundCanAllowTransfer() {
        GameState s = transferPosition(false, false);
        int d = s.getDefenderIndex();
        new GameEngine(s).transfer(d, matching(s, false));
        assertEquals(d, s.getAttackerIndex());
        assertEquals(2, s.getTable().size());
    }
    @Test void lowerTrumpCannotBeatHigher() {
        assertFalse(new Card(Rank.SIX, Suit.HEARTS).beats(new Card(Rank.SEVEN, Suit.HEARTS), Suit.HEARTS));
    }
    @Test void handsAreReadOnly() {
        GameState s = new GameState(List.of("А", "Б"), 42);
        assertThrows(UnsupportedOperationException.class, () -> s.getPlayers().getFirst().getHand().clear());
    }
    @Test void transferCannotExceedNextHand() {
        // В игре вдвоём ищем позицию, где атакующий потратил почти всю руку.
        for (long seed = 0; seed < 3000; seed++) {
            BotGame game = new BotGame(List.of("А", "Б"), List.of(new SimpleBot(), new SimpleBot()), seed);
            GameState s = game.getState();
            while (!s.isFinished() && s.getRoundNumber() < 100) {
                int a = s.getAttackerIndex(), d = s.getDefenderIndex();
                if (s.isTransferAllowed() && s.getPlayers().get(a).getCardCount() <= 2) {
                    for (Card attack : s.getPlayers().get(a).getHand()) {
                        Card match = s.getPlayers().get(d).getHand().stream().filter(c -> c.rank() == attack.rank()).findFirst().orElse(null);
                        if (match == null) continue;
                        GameEngine e = new GameEngine(s);
                        e.attack(a, attack);
                        assertThrows(IllegalArgumentException.class, () -> e.transfer(d, match));
                        assertEquals(1, s.getTable().size());
                        assertEquals(d, s.getDefenderIndex());
                        return;
                    }
                }
                game.playRound();
            }
        }
        fail("Нет подходящей позиции");
    }
    @Test void openTrumpDisappearsWhenStockEmpty() {
        BotGame game = new BotGame(List.of("А", "Б"), List.of(new SimpleBot(), new TransferBot()), 42);
        assertTrue(game.getState().isTrumpOpen());
        game.play();
        assertFalse(game.getState().isTrumpOpen());
    }
    @Test void closedTrumpCannotBeShown() {
        for (long seed = 0; seed < 3000; seed++) {
            BotGame game = new BotGame(List.of("А", "Б"), List.of(new SimpleBot(), new SimpleBot()), seed);
            GameState s = game.getState();
            while (!s.isFinished() && s.getRoundNumber() < 100) {
                if (!s.isTrumpOpen()) {
                    int a = s.getAttackerIndex(), d = s.getDefenderIndex();
                    for (Card attack : s.getPlayers().get(a).getHand()) {
                        Card match = s.getPlayers().get(d).getHand().stream()
                                .filter(c -> c.rank() == attack.rank() && c.suit() == s.getTrumpSuit())
                                .findFirst().orElse(null);
                        if (match == null) continue;
                        GameEngine e = new GameEngine(s);
                        e.attack(a, attack);
                        assertThrows(IllegalArgumentException.class, () -> e.transferByShowingTrump(d, match));
                        assertEquals(d, s.getDefenderIndex());
                        return;
                    }
                }
                game.playRound();
            }
        }
        fail("Нет позиции с закрытым козырем");
    }
    @Test void completeGameDoesNotPrint() {
        java.io.PrintStream original = System.out;
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        try {
            System.setOut(new java.io.PrintStream(output));
            new BotGame(List.of("А", "Б"), List.of(new SimpleBot(), new TransferBot()), 42).play();
        } finally {
            System.setOut(original);
        }
        assertEquals(0, output.size());
    }
}
