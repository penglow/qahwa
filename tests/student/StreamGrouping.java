// Uses: streams, groupingBy, records, Comparator
import java.util.*;
import java.util.stream.*;
public class StreamGrouping {
    record Student(String name, String dept, int score) {}
    public static void main(String[] args) {
        List<Student> s = List.of(
            new Student("Lina", "CS", 91), new Student("Sami", "EE", 78),
            new Student("Noor", "CS", 67), new Student("Fadi", "ME", 85),
            new Student("Rana", "EE", 95));
        Map<String, List<String>> by = s.stream().collect(Collectors.groupingBy(
            Student::dept, TreeMap::new, Collectors.mapping(Student::name, Collectors.toList())));
        System.out.println(by);
        Map<String, Double> avg = s.stream().collect(Collectors.groupingBy(Student::dept, Collectors.averagingInt(Student::score)));
        System.out.println(avg);
        Map<Boolean, Long> pass = s.stream().collect(Collectors.partitioningBy(x -> x.score() >= 80, Collectors.counting()));
        System.out.println(pass);
        s.stream().sorted(Comparator.comparingInt(Student::score).reversed()).limit(3)
            .forEach(x -> System.out.println(x));
    }
}
