import java.util.*;

/** `List.of`, `List.copyOf` and the names of the classes behind lists. */
class Unchangeable {
    public static void main(String[] args) {
        List<Integer> none = List.of(), one = List.of(1), two = List.of(1, 2), many = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        System.out.println(none + "" + one + two + many + many.size() + List.of(new String[] {"a", "b", "c"}) + List.<Object>of("x", 1));
        System.out.println(two.getClass() + " " + many.getClass() + " " + Arrays.asList(1).getClass() + " " + new ArrayList<>(two).subList(0, 1).getClass().getName());
        System.out.println(two.equals(new ArrayList<>(two)) + " " + new LinkedList<>(two).equals(two) + " " + two.hashCode() + " " + many.indexOf(3) + many.contains(13) + " " + many.subList(2, 4) + many.get(11));
        System.out.println(List.copyOf(new ArrayList<>(many)).equals(many) + " " + (List.copyOf(many) == many));
        for (int x : many) if (x > 10) System.out.print(x + " ");
        System.out.println(Collections.unmodifiableList(new ArrayList<>(two)));
        List<Object> self = new ArrayList<>();
        self.add(self);
        self.add(null);
        System.out.println(self);
        many.add(3);
    }
}
