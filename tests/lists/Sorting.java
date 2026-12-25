import java.util.*;

/** `Collections`, `Comparator` and the sort: stable, and in the order of the JDK's comparisons. */
class Sorting {
    static class Person implements Comparable<Person> {
        final String name; final int age;
        Person(String name, int age) { this.name = name; this.age = age; }
        public int compareTo(Person o) { return Integer.compare(age, o.age); }
        public String toString() { return name + age; }
    }
    static class ByName implements Comparator<Person> { public int compare(Person a, Person b) { return a.name.compareTo(b.name); } }
    public static void main(String[] args) {
        List<Person> p = new ArrayList<>(List.of(new Person("bo", 5), new Person("al", 7), new Person("cy", 5), new Person("di", 1)));
        Collections.sort(p);
        System.out.println(p);
        Collections.sort(p, new ByName());
        System.out.println(p);
        p.sort(new ByName().reversed());
        System.out.println(p);
        p.sort(null);
        System.out.println(p + " " + Collections.max(p) + Collections.min(p) + Collections.max(p, new ByName()));
        p.sort(new Comparator<Person>() {
            @Override public int compare(Person a, Person b) { System.out.print(a.name + b.name + " "); return b.age - a.age; }
        }.thenComparing(new ByName()));
        System.out.println(p);
        List<Integer> l = new LinkedList<>(Arrays.asList(5, 3, 9, 1, 3));
        Collections.sort(l);
        System.out.println(l + " " + Collections.binarySearch(l, 5) + " " + Collections.binarySearch(l, 4));
        Collections.reverse(l);
        Collections.swap(l, 0, 4);
        System.out.println(l + " " + Collections.frequency(l, 3));
        l.sort(Collections.reverseOrder());
        System.out.println(l + " " + l.getFirst().equals(9));
        l.sort(Comparator.naturalOrder());
        Collections.addAll(l, 4, 4);
        System.out.println(l + " " + Collections.nCopies(3, "x") + Collections.emptyList());
        List<Integer> many = new ArrayList<>();
        for (int i = 0, x = 7; i < 100; i++, x = x * 31 % 101) many.add(x);
        Collections.sort(many, Collections.reverseOrder());
        System.out.println(many.subList(0, 5) + " " + many.get(99));
    }
}
