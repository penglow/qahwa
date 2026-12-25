import java.util.*;

// Lists without a class name of their own: the constructor of their superclass is protected.
class OwnAnonymous {
    static int modCount = 7;

    static List<Integer> squares(int n) {
        return new AbstractList<>() {
            public Integer get(int i) {
                return i * i;
            }
            public int size() {
                return n + modCount;
            }
        };
    }

    public static void main(String[] args) {
        System.out.println(squares(5));
        System.out.println(squares(5).subList(2, 4).reversed());
        System.out.println(new AbstractCollection<String>() {
            public Iterator<String> iterator() {
                return List.of("a", "b").iterator();
            }
            public int size() {
                return 2;
            }
        });
        List<String> l = new ArrayList<>() {
            public boolean add(String s) {
                return super.add(s + modCount);
            }
        };
        l.add("x");
        l.addAll(List.of("y", "z"));
        l.sort(String.CASE_INSENSITIVE_ORDER.reversed());
        System.out.println(l + String.join("+", l) + String.join(", ", List.of()) + String.join("-", Arrays.asList("a", null)));
    }
}
