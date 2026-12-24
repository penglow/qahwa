// Sorting objects with comparators built from lambdas, and an int[].
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class SortLambda {
    static class Person {
        final int age;
        final String name;

        Person(int age, String name) {
            this.age = age;
            this.name = name;
        }
    }

    public static void main(String[] args) {
        long check = 0;
        int seed = 5;
        for (int round = 0; round < 5; round++) {
            List<Person> people = new ArrayList<>();
            int[] numbers = new int[60_000];
            for (int i = 0; i < 12_000; i++) {
                seed = seed * 1103515245 + 12345;
                people.add(new Person((seed >>> 16) % 90, "n" + ((seed >>> 8) & 1023)));
            }
            for (int i = 0; i < numbers.length; i++) {
                seed = seed * 1103515245 + 12345;
                numbers[i] = seed;
            }
            people.sort((a, b) -> a.age != b.age ? Integer.compare(a.age, b.age) : a.name.compareTo(b.name));
            for (Person person : people) check = check * 31 + person.age + person.name.hashCode();
            people.sort(Comparator.comparing((Person p) -> p.name).thenComparing(p -> -p.age));
            for (Person person : people) check = check * 31 + person.age + person.name.hashCode();
            Arrays.sort(numbers);
            for (int i = 0; i < numbers.length; i += 100) check = check * 31 + numbers[i];
        }
        System.out.println(check);
    }
}
