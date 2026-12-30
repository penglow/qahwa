import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CrashCardGame {
    enum Suit {
        CLUBS("clubs"),
        DIAMONDS("diamonds"),
        HEARTS("hearts"),
        SPADES("spades");

        final String label;

        Suit(String label) {
            this.label = label;
        }

        boolean red() {
            return this == DIAMONDS || this == HEARTS;
        }
    }

    enum Rank {
        TWO(2, "2") {
            @Override
            int chipValue() {
                return 2;
            }
        },
        FIVE(5, "5") {
            @Override
            int chipValue() {
                return 5;
            }
        },
        EIGHT(8, "8") {
            @Override
            int chipValue() {
                return 8;
            }
        },
        JACK(11, "J") {
            @Override
            int chipValue() {
                return 12;
            }
        },
        ACE(14, "A") {
            @Override
            int chipValue() {
                return 20;
            }
        };

        final int order;
        final String symbol;

        Rank(int order, String symbol) {
            this.order = order;
            this.symbol = symbol;
        }

        abstract int chipValue();

        String title() {
            return symbol + " (" + order + ")";
        }
    }

    record Card(Suit suit, Rank rank) implements Comparable<Card> {
        Card {
            if (suit == null || rank == null) {
                throw new IllegalArgumentException("card needs suit and rank");
            }
        }

        @Override
        public int compareTo(Card other) {
            int byRank = Integer.compare(rank.order, other.rank.order);
            return byRank != 0 ? byRank : Integer.compare(suit.ordinal(), other.suit.ordinal());
        }

        @Override
        public String toString() {
            return rank.symbol + suit.name().charAt(0);
        }

        int value() {
            return rank.chipValue() + (suit.red() ? 1 : 0);
        }
    }

    static class EmptyDeckException extends RuntimeException {
        EmptyDeckException(String message) {
            super(message);
        }
    }

    static class Deck {
        private final List<Card> cards = new ArrayList<>();

        void add(Card card) {
            cards.add(card);
        }

        int size() {
            return cards.size();
        }

        Card draw(String who) {
            if (cards.isEmpty()) {
                throw new EmptyDeckException("no cards left for " + who);
            }
            return cards.remove(cards.size() - 1);
        }

        void shuffle(java.util.Random random) {
            Collections.shuffle(cards, random);
        }
    }

    static List<Card> dealHand(Deck deck, String who, int count) {
        List<Card> hand = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            hand.add(deck.draw(who));
        }
        Collections.sort(hand);
        return hand;
    }

    static int score(List<Card> hand) {
        int total = 0;
        for (Card card : hand) {
            total += card.value();
        }
        return total;
    }

    public static void main(String[] args) {
        Deck deck = new Deck();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                deck.add(new Card(suit, rank));
            }
        }
        deck.shuffle(new java.util.Random(9));
        System.out.println("deck built: " + deck.size() + " cards");
        System.out.println("suits: " + List.of(Suit.values()));
        System.out.println("ranks: " + List.of(Rank.values()));
        int round = 1;
        while (round <= 5) {
            List<Card> first = dealHand(deck, "north", 2);
            List<Card> second = dealHand(deck, "south", 2);
            System.out.println("round " + round + ": " + first + " (" + score(first) + ") vs "
                    + second + " (" + score(second) + ")");
            if (score(first) > score(second)) {
                System.out.println("  north takes it");
            } else if (score(second) > score(first)) {
                System.out.println("  south takes it");
            } else {
                System.out.println("  tie");
            }
            round++;
        }
        System.out.println("remaining in deck: " + deck.size());
        System.out.println("one more card: " + dealHand(deck, "east", 2));
        System.out.println("never printed");
    }
}
