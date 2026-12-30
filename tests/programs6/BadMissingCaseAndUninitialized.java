import java.util.ArrayList;
import java.util.List;

public class BadMissingCaseAndUninitialized {
    enum Grade {
        LOW(1),
        MID(2),
        HIGH(3),
        TOP(4);

        final int weight;

        Grade(int weight) {
            this.weight = weight;
        }

        boolean passing() {
            return weight >= 2;
        }
    }

    record Student(String name, Grade grade, int points) {
        Student {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("name required");
            }
            if (points < 0) {
                throw new IllegalArgumentException("points cannot be negative");
            }
        }

        String render() {
            return name + " " + grade + " " + points;
        }
    }

    static int weightOf(Grade grade) {
        return switch (grade) {
            case LOW -> 1;
            case MID -> 2;
            case HIGH -> 3;
        };
    }

    static int bonusFor(int points) {
        int bonus;
        if (points >= 80) {
            bonus = 10;
        }
        return points + bonus;
    }

    static int totalWeight(List<Student> students) {
        int total = 0;
        for (Student student : students) {
            total += weightOf(student.grade()) + bonusFor(student.points());
        }
        return total;
    }

    public static void main(String[] args) {
        List<Student> students = new ArrayList<>(List.of(
                new Student("mira", Grade.HIGH, 88),
                new Student("tavi", Grade.MID, 74),
                new Student("jules", Grade.TOP, 95),
                new Student("noor", Grade.LOW, 60)));
        try {
            students.add(new Student("bad", Grade.MID, -1));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("grades: " + List.of(Grade.values()));
        for (Student student : students) {
            System.out.println("  " + student.render() + " passing=" + student.grade().passing());
        }
        System.out.println("total weight: " + totalWeight(students));
        System.out.println("valueOf compare: " + Grade.valueOf("TOP").compareTo(Grade.LOW));
        System.out.println("count: " + students.size());
        System.out.println("first: " + students.get(0).render());
    }
}
