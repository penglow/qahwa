import java.util.ArrayList;
import java.util.List;

public class BadForgottenYield {
    enum Kind {
        QUIZ(10),
        EXAM(40),
        PROJECT(30);

        final int base;

        Kind(int base) {
            this.base = base;
        }

        boolean major() {
            return base >= 30;
        }
    }

    record Task(String title, Kind kind, int points) {
        Task {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("title required");
            }
            if (points <= 0) {
                throw new IllegalArgumentException("points must be positive");
            }
        }

        String label() {
            return title + " (" + kind + ", " + points + " pts)";
        }
    }

    static String weight(Task task) {
        return switch (task.kind()) {
            case QUIZ -> "short";
            case EXAM -> {
                int bonus = task.points() / 10;
                System.out.println("exam bonus " + bonus);
            }
            case PROJECT -> "long";
        };
    }

    static int scored(Task task, int earned) {
        return task.kind().base + earned;
    }

    public static void main(String[] args) {
        List<Task> tasks = new ArrayList<>(List.of(
                new Task("map quiz", Kind.QUIZ, 20),
                new Task("midterm", Kind.EXAM, 80),
                new Task("harbor model", Kind.PROJECT, 60),
                new Task("final exam", Kind.EXAM, 100)));
        try {
            tasks.add(new Task("broken", Kind.QUIZ, 0));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("kinds: " + List.of(Kind.values()));
        for (Task task : tasks) {
            System.out.println("  " + task.label() + " major=" + task.kind().major());
        }
        int total = 0;
        for (Task task : tasks) {
            String w = weight(task);
            total += scored(task, task.points());
            System.out.println("  " + task.title() + " weight=" + w + " score=" + scored(task, task.points()));
        }
        System.out.println("total points: " + total);
        System.out.println("valueOf compare: " + Kind.valueOf("EXAM").compareTo(Kind.QUIZ));
    }
}
