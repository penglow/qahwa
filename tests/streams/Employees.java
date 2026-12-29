import java.util.*;
import java.util.stream.*;

/** Employee statistics using grouping, summarizing, partitioning and sorting. */
class Employees {
    static class Employee {
        private final String name;
        private final String department;
        private final int salary;

        Employee(String name, String department, int salary) {
            this.name = name;
            this.department = department;
            this.salary = salary;
        }

        String getName() { return name; }
        String getDepartment() { return department; }
        int getSalary() { return salary; }
    }

    public static void main(String[] args) {
        List<Employee> employees = List.of(
                new Employee("ann", "sales", 52000),
                new Employee("ben", "sales", 48000),
                new Employee("cat", "engineering", 95000),
                new Employee("dan", "engineering", 105000),
                new Employee("eve", "support", 61000),
                new Employee("fay", "sales", 70000));
        Comparator<Employee> bySalary = Comparator.comparingInt(Employee::getSalary).thenComparing(Employee::getName);

        Map<String, Long> counts = employees.stream().collect(
                Collectors.groupingBy(Employee::getDepartment, TreeMap::new, Collectors.counting()));
        System.out.println("counts " + counts);
        Map<String, Integer> totals = employees.stream().collect(
                Collectors.groupingBy(Employee::getDepartment, TreeMap::new, Collectors.summingInt(Employee::getSalary)));
        System.out.println("totals " + totals);
        Map<String, Double> averages = employees.stream().collect(
                Collectors.groupingBy(Employee::getDepartment, TreeMap::new, Collectors.averagingInt(Employee::getSalary)));
        System.out.println("averages " + averages);
        System.out.println("summary " + employees.stream().collect(Collectors.summarizingInt(Employee::getSalary)));

        Map<String, String> topByDept = employees.stream().collect(
                Collectors.groupingBy(Employee::getDepartment, TreeMap::new,
                        Collectors.collectingAndThen(Collectors.maxBy(bySalary),
                                o -> o.map(Employee::getName).orElse("none"))));
        System.out.println("top by dept " + topByDept);
        Map<Boolean, List<String>> high = employees.stream().collect(
                Collectors.partitioningBy(e -> e.getSalary() >= 60000,
                        Collectors.mapping(Employee::getName, Collectors.toList())));
        System.out.println("high " + high.get(true) + " low " + high.get(false));
        System.out.println("high count " + new TreeMap<>(employees.stream().collect(
                Collectors.partitioningBy(e -> e.getSalary() >= 60000, Collectors.counting()))));

        Optional<Employee> best = employees.stream().max(bySalary);
        System.out.println("best " + best.map(e -> e.getName() + " " + e.getSalary()).orElse("none"));
        List<String> ranked = employees.stream()
                .sorted(bySalary.reversed())
                .map(e -> e.getName() + ":" + e.getDepartment() + ":" + e.getSalary())
                .limit(3)
                .collect(Collectors.toList());
        System.out.println("ranked " + ranked);
        String names = employees.stream().map(Employee::getName).sorted().collect(Collectors.joining(", "));
        System.out.println("names " + names);
        System.out.println("sales names " + employees.stream()
                .filter(e -> e.getDepartment().equals("sales"))
                .map(Employee::getName)
                .collect(Collectors.joining(" / ")));
        System.out.println("salary stats " + employees.stream().mapToInt(Employee::getSalary).summaryStatistics());

        List<Employee> empty = List.of();
        System.out.println("empty best " + empty.stream().max(bySalary));
        System.out.println("empty totals " + empty.stream().collect(
                Collectors.groupingBy(Employee::getDepartment, TreeMap::new, Collectors.summingInt(Employee::getSalary))));
        System.out.println("empty stats " + empty.stream().collect(Collectors.summarizingInt(Employee::getSalary)));
        System.out.println("empty count " + empty.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting())));
    }
}
