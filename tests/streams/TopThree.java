import java.util.*;
import java.util.stream.*;

/** The top three players by score, with ties broken by name. */
class TopThree {
    static class Player {
        private final String name;
        private final int score;

        Player(String name, int score) {
            this.name = name;
            this.score = score;
        }

        String getName() { return name; }
        int getScore() { return score; }
    }

    static List<String> topThree(List<Player> players) {
        return players.stream()
                .sorted(Comparator.comparingInt(Player::getScore).reversed().thenComparing(Player::getName))
                .limit(3)
                .map(p -> p.getName() + " (" + p.getScore() + ")")
                .collect(Collectors.toList());
    }

    public static void main(String[] args) {
        List<Player> players = List.of(
                new Player("ann", 90),
                new Player("ben", 70),
                new Player("cat", 90),
                new Player("dan", 60),
                new Player("eve", 80),
                new Player("fay", 70));
        System.out.println("top " + topThree(players));
        List<Player> two = List.of(new Player("a", 5), new Player("b", 4));
        System.out.println("two " + topThree(two));
        System.out.println("empty " + topThree(List.of()));
        List<Player> one = List.of(new Player("solo", 10));
        System.out.println("one " + topThree(one));
        List<Player> ties = List.of(
                new Player("zoe", 50),
                new Player("amy", 50),
                new Player("bob", 50),
                new Player("cal", 50));
        System.out.println("ties " + topThree(ties));

        Optional<Player> winner = players.stream()
                .max(Comparator.comparingInt(Player::getScore).thenComparing(Player::getName, Comparator.reverseOrder()));
        System.out.println("winner " + winner.map(Player::getName).orElse("none"));
        int total = players.stream().mapToInt(Player::getScore).sum();
        double average = players.stream().mapToInt(Player::getScore).average().orElse(0.0);
        System.out.println("total " + total + " average " + average);
        List<String> over75 = players.stream()
                .filter(p -> p.getScore() > 75)
                .map(Player::getName)
                .sorted()
                .collect(Collectors.toList());
        System.out.println("over75 " + over75);
        Map<Integer, List<String>> byScore = players.stream().collect(
                Collectors.groupingBy(Player::getScore, TreeMap::new,
                        Collectors.mapping(Player::getName, Collectors.toList())));
        System.out.println("by score " + byScore);
        String names = players.stream().map(Player::getName).sorted().collect(Collectors.joining(" / "));
        System.out.println("names " + names);
        boolean anyPerfect = players.stream().anyMatch(p -> p.getScore() == 100);
        boolean allPass = players.stream().allMatch(p -> p.getScore() >= 60);
        System.out.println("any perfect " + anyPerfect + " all pass " + allPass);
    }
}
