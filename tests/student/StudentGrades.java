// Uses: arrays of objects, stream statistics, ternary
import java.util.*;
import java.util.stream.*;
public class StudentGrades {
    static class Student {
        private String name;
        private int[] marks;
        Student(String name, int... marks) { this.name = name; this.marks = marks; }
        double average() { return Arrays.stream(marks).average().orElse(0); }
        char grade() {
            double a = average();
            return a >= 90 ? 'A' : a >= 80 ? 'B' : a >= 70 ? 'C' : 'F';
        }
        String getName() { return name; }
    }
    public static void main(String[] args) {
        Student[] c = {
            new Student("Huda", 95, 91, 88), new Student("Zaid", 70, 72, 69),
            new Student("Maha", 80, 85, 90), new Student("Yusuf")
        };
        Arrays.sort(c, (x, y) -> Double.compare(y.average(), x.average()));
        for (Student s : c) {
            System.out.printf("%-5s %6.2f %c%n", s.getName(), s.average(), s.grade());
        }
        var stats = Arrays.stream(c).mapToDouble(Student::average).summaryStatistics();
        System.out.println(stats.getMin() + " " + stats.getMax() + " " + stats.getAverage());
        System.out.println(Arrays.stream(c).map(Student::getName).collect(Collectors.joining(", ")));
    }
}
