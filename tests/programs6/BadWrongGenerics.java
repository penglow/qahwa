import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BadWrongGenerics {
    enum Slot {
        MORNING("morning"),
        AFTERNOON("afternoon"),
        EVENING("evening");

        final String label;

        Slot(String label) {
            this.label = label;
        }

        boolean busy() {
            return this != AFTERNOON;
        }
    }

    record Lesson(String name, Slot slot, int minutes) {
        Lesson {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("lesson name required");
            }
            if (minutes <= 0) {
                throw new IllegalArgumentException("minutes must be positive");
            }
        }

        String render() {
            return String.format("%-10s %-10s %3d min", name, slot.label, minutes);
        }
    }

    static Map<String, Integer> minuteTotals(List<Lesson> lessons) {
        Map<String, Integer> totals = new HashMap<>();
        for (Lesson lesson : lessons) {
            totals.merge(lesson.slot().label, lesson.minutes(), Integer::sum);
        }
        return totals;
    }

    static Map<String, Integer> buildDefaults() {
        Map<String, Integer> defaults = new HashMap<String, String>();
        return defaults;
    }

    static List<String> namesOf(List<Lesson> lessons) {
        List<String> names = new ArrayList<>();
        for (Lesson lesson : lessons) {
            names.add(lesson.name());
        }
        return names;
    }

    public static void main(String[] args) {
        List<Lesson> lessons = new ArrayList<>(List.of(
                new Lesson("reading", Slot.MORNING, 45),
                new Lesson("writing", Slot.MORNING, 30),
                new Lesson("lab", Slot.AFTERNOON, 90),
                new Lesson("music", Slot.EVENING, 40)));
        try {
            lessons.add(new Lesson("", Slot.MORNING, 10));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("slots: " + List.of(Slot.values()));
        for (Lesson lesson : lessons) {
            System.out.println("  " + lesson.render() + " busy=" + lesson.slot().busy());
        }
        System.out.println("minute totals: " + minuteTotals(lessons));
        System.out.println("lesson names: " + namesOf(lessons));
        Map<String, Integer> defaults = buildDefaults();
        System.out.println("defaults size: " + defaults.size());
        System.out.println("valueOf compare: " + Slot.valueOf("EVENING").compareTo(Slot.MORNING));
        System.out.println("total minutes: " + lessons.stream().mapToInt(Lesson::minutes).sum());
    }
}
