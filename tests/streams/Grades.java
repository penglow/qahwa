import java.util.*;
import java.util.stream.*;

/** Grades per class: grouping, averages, summaries and passing students. */
class Grades {
    static class Student {
        private final String name;
        private final String group;
        private final int score;

        Student(String name, String group, int score) {
            this.name = name;
            this.group = group;
            this.score = score;
        }

        String getName() { return name; }
        String getGroup() { return group; }
        int getScore() { return score; }
    }

    public static void main(String[] args) {
        List<Student> students = new ArrayList<>();
        students.add(new Student("ann", "A", 90));
        students.add(new Student("ben", "B", 55));
        students.add(new Student("cat", "A", 72));
        students.add(new Student("dan", "B", 80));
        students.add(new Student("eve", "A", 60));
        students.add(new Student("fay", "C", 100));

        Map<String, List<String>> names = students.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new,
                        Collectors.mapping(Student::getName, Collectors.toList())));
        System.out.println("names " + names);
        Map<String, Long> counts = students.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new, Collectors.counting()));
        System.out.println("counts " + counts);
        Map<String, Double> averages = students.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new, Collectors.averagingInt(Student::getScore)));
        System.out.println("averages " + averages);
        Map<String, IntSummaryStatistics> stats = students.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new, Collectors.summarizingInt(Student::getScore)));
        for (Map.Entry<String, IntSummaryStatistics> e : stats.entrySet()) {
            System.out.println("stats " + e.getKey() + " " + e.getValue());
        }
        Map<String, Integer> totals = students.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new, Collectors.summingInt(Student::getScore)));
        System.out.println("totals " + totals);

        Map<Boolean, List<String>> passing = students.stream().collect(
                Collectors.partitioningBy(s -> s.getScore() >= 60,
                        Collectors.mapping(Student::getName, Collectors.toList())));
        System.out.println("passing " + passing.get(true));
        System.out.println("failing " + passing.get(false));
        Map<Boolean, Long> passCounts = students.stream().collect(
                Collectors.partitioningBy(s -> s.getScore() >= 75, Collectors.counting()));
        System.out.println("high scores " + new TreeMap<>(passCounts));

        Optional<Student> best = students.stream().max(Comparator.comparingInt(Student::getScore));
        System.out.println("best " + best.map(s -> s.getName() + " " + s.getScore()).orElse("none"));
        List<String> ranked = students.stream()
                .sorted(Comparator.comparingInt(Student::getScore).reversed().thenComparing(Student::getName))
                .map(s -> s.getName() + ":" + s.getScore())
                .limit(3)
                .collect(Collectors.toList());
        System.out.println("ranked " + ranked);
        String allNames = students.stream().map(Student::getName).sorted().collect(Collectors.joining(", "));
        System.out.println("all " + allNames);

        List<Student> empty = List.of();
        System.out.println("empty best " + empty.stream().max(Comparator.comparingInt(Student::getScore)));
        System.out.println("empty averages " + empty.stream().collect(
                Collectors.groupingBy(Student::getGroup, TreeMap::new, Collectors.averagingInt(Student::getScore))));
    }
}
