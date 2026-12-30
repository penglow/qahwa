import java.util.ArrayList;
import java.util.List;

public class BadUninitialized {
    enum Band {
        LOW(0, 59),
        MID(60, 79),
        HIGH(80, 100);

        final int min;
        final int max;

        Band(int min, int max) {
            this.min = min;
            this.max = max;
        }

        static Band fromScore(int score) {
            for (Band band : values()) {
                if (score >= band.min && score <= band.max) {
                    return band;
                }
            }
            return LOW;
        }
    }

    record Score(String name, int points) {
        Score {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("name required");
            }
            if (points < 0 || points > 100) {
                throw new IllegalArgumentException("points out of range: " + points);
            }
        }

        Band band() {
            return Band.fromScore(points);
        }

        String render() {
            return name + ": " + points + " (" + band() + ")";
        }
    }

    static int bonus(int points) {
        int bonus;
        if (points >= 90) {
            bonus = 10;
        }
        return points + bonus;
    }

    static int adjusted(List<Score> scores) {
        int total = 0;
        for (Score score : scores) {
            total += bonus(score.points());
        }
        return total;
    }

    public static void main(String[] args) {
        List<Score> scores = new ArrayList<>(List.of(
                new Score("mira", 95),
                new Score("tavi", 72),
                new Score("jules", 84),
                new Score("noor", 61)));
        try {
            scores.add(new Score("bad", 120));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("bands: " + List.of(Band.values()));
        for (Score score : scores) {
            System.out.println("  " + score.render() + " adjusted=" + bonus(score.points()));
        }
        System.out.println("total adjusted: " + adjusted(scores));
        System.out.println("valueOf compare: " + Band.valueOf("HIGH").compareTo(Band.LOW));
        System.out.println("count: " + scores.size());
    }
}
