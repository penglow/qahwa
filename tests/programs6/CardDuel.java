// needs EnumMap and class literals
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class CardDuel {
    enum Suit {
        CLUBS("clubs", false),
        DIAMONDS("diamonds", true),
        HEARTS("hearts", true),
        SPADES("spades", false);

        final String label;
        final boolean red;

        Suit(String label, boolean red) {
            this.label = label;
            this.red = red;
        }

        String code() {
            return name().substring(0, 1);
        }

        String color() {
            return red ? "red" : "black";
        }
    }

    enum Rank {
        TWO(2, "2") {
            @Override
            int points() {
                return 2;
            }
        },
        THREE(3, "3") {
            @Override
            int points() {
                return 3;
            }
        },
        FOUR(4, "4") {
            @Override
            int points() {
                return 4;
            }
        },
        FIVE(5, "5") {
            @Override
            int points() {
                return 5;
            }
        },
        SIX(6, "6") {
            @Override
            int points() {
                return 6;
            }
        },
        SEVEN(7, "7") {
            @Override
            int points() {
                return 7;
            }
        },
        EIGHT(8, "8") {
            @Override
            int points() {
                return 8;
            }
        },
        NINE(9, "9") {
            @Override
            int points() {
                return 9;
            }
        },
        TEN(10, "10") {
            @Override
            int points() {
                return 10;
            }
        },
        JACK(11, "J") {
            @Override
            int points() {
                return 12;
            }
        },
        QUEEN(12, "Q") {
            @Override
            int points() {
                return 14;
            }
        },
        KING(13, "K") {
            @Override
            int points() {
                return 16;
            }
        },
        ACE(14, "A") {
            @Override
            int points() {
                return 20;
            }
        };

        final int value;
        final String symbol;

        Rank(int value, String symbol) {
            this.value = value;
            this.symbol = symbol;
        }

        abstract int points();

        boolean face() {
            return value >= 11;
        }
    }

    record Card(Suit suit, Rank rank) implements Comparable<Card> {
        Card {
            Objects.requireNonNull(suit, "suit");
            Objects.requireNonNull(rank, "rank");
        }

        @Override
        public int compareTo(Card other) {
            int byRank = Integer.compare(rank.value, other.rank.value);
            return byRank != 0 ? byRank : Integer.compare(suit.ordinal(), other.suit.ordinal());
        }

        @Override
        public String toString() {
            return rank.symbol + suit.code();
        }
    }

    record Trick(Card lead, Card follow, String winner) {
    }

    static boolean beats(Card challenger, Card current, Suit trump) {
        if (challenger.suit() == current.suit()) {
            return challenger.rank().value > current.rank().value;
        }
        return challenger.suit() == trump && current.suit() != trump;
    }

    static Card playTrick(Card lead, Card follow, Suit trump) {
        Card winner = beats(follow, lead, trump) ? follow : lead;
        String name = winner == lead ? "leader" : "follower";
        System.out.println("    trick " + lead + " vs " + follow + " -> " + winner + " (" + name + ", "
                + winner.rank().points() + " pts)");
        return winner;
    }

    public static void main(String[] args) {
        List<Card> deck = new ArrayList<>();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                deck.add(new Card(suit, rank));
            }
        }
        Collections.shuffle(deck, new Random(17));
        Suit trump = Suit.HEARTS;
        System.out.println("card types: " + Card.class.getSimpleName() + ", " + Suit.class.getSimpleName()
                + ", " + Rank.class.getSimpleName() + " / " + Rank.class.getName());
        System.out.println("trump is " + trump + " (" + trump.color() + "), all suits: "
                + java.util.Arrays.toString(Suit.values()));

        List<Card> handA = new ArrayList<>(deck.subList(0, 6));
        List<Card> handB = new ArrayList<>(deck.subList(6, 12));
        Collections.sort(handA);
        Collections.sort(handB);
        System.out.println("hand A: " + handA);
        System.out.println("hand B: " + handB);

        EnumMap<Suit, Integer> suitCountA = new EnumMap<>(Suit.class);
        EnumMap<Suit, Integer> suitCountB = new EnumMap<>(Suit.class);
        for (Suit suit : Suit.values()) {
            suitCountA.put(suit, 0);
            suitCountB.put(suit, 0);
        }
        for (Card card : handA) {
            suitCountA.merge(card.suit(), 1, Integer::sum);
        }
        for (Card card : handB) {
            suitCountB.merge(card.suit(), 1, Integer::sum);
        }
        System.out.println("A suits: " + suitCountA);
        System.out.println("B suits: " + suitCountB);

        int tricksA = 0;
        int tricksB = 0;
        int pointsA = 0;
        int pointsB = 0;
        System.out.println("playing six tricks with trump " + trump.label + ":");
        for (int i = 0; i < 6; i++) {
            Card lead = handA.get(i);
            Card follow = handB.get((i + 2) % 6);
            System.out.println("  round " + (i + 1) + ":");
            Card winner = playTrick(lead, follow, trump);
            if (handA.contains(winner) && winner == lead) {
                tricksA++;
                pointsA += winner.rank().points();
            } else {
                tricksB++;
                pointsB += winner.rank().points();
            }
        }
        System.out.println("score A: tricks=" + tricksA + " points=" + pointsA);
        System.out.println("score B: tricks=" + tricksB + " points=" + pointsB);

        System.out.println();
        System.out.println("rank points:");
        StringBuilder row = new StringBuilder();
        for (Rank rank : Rank.values()) {
            row.append(rank.symbol).append('=').append(rank.points());
            if (rank.face()) {
                row.append("*");
            }
            row.append(' ');
        }
        System.out.println("  " + row.toString().trim());
        System.out.println("  suit order: ");
        for (Suit suit : Suit.values()) {
            System.out.printf("    %d %-8s %-5s %s%n", suit.ordinal(), suit.name(), suit.code(), suit.color());
        }
        System.out.println("valueOf: " + Rank.valueOf("QUEEN").compareTo(Rank.JACK));
        System.out.println("Ace rank ordinal: " + Rank.ACE.ordinal() + ", suit compare: "
                + Suit.CLUBS.compareTo(Suit.SPADES));
        System.out.println("top card by natural order: " + Collections.max(handA));
        System.out.println("deck classes: " + Card.class.getSimpleName() + ", " + Suit.class.getSimpleName());
    }
}
