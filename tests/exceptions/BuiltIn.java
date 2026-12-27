/** JLS 11.2: built-in failures of java.lang and java.util, with their messages. */
import java.util.*;

class BuiltIn {
    static String nullStr;
    static Integer nullBox;
    static int[] nullArr;
    static int[] shortArr = new int[2];

    static void show(String name, Runnable body) {
        try {
            body.run();
            System.out.println(name + ": no exception");
        } catch (Throwable t) {
            System.out.println(name + ": " + t.getClass().getName() + " msg=" + t.getMessage() + " str=" + t);
        }
    }

    public static void main(String[] args) {
        show("int-div", () -> { int z = 0; int r = 5 / z; System.out.println(r); });
        show("int-mod", () -> { int z = 0; int r = 5 % z; System.out.println(r); });
        show("long-div", () -> { long z = 0L; long r = 5L / z; System.out.println(r); });
        show("long-mod", () -> { long z = 0L; long r = 5L % z; System.out.println(r); });
        show("null-field", () -> System.out.println(nullStr.length()));
        show("null-method", () -> { String s = null; System.out.println(s.trim()); });
        show("null-array-read", () -> System.out.println(nullArr[0]));
        show("null-array-store", () -> nullArr[1] = 7);
        show("null-unbox-add", () -> System.out.println(nullBox + 1));
        show("null-unbox-cast", () -> { int k = nullBox; System.out.println(k); });
        show("index-negative", () -> System.out.println(shortArr[-1]));
        show("index-too-large", () -> System.out.println(shortArr[2]));
        show("index-store-too-large", () -> shortArr[2] = 3);
        show("neg-size", () -> { int[] a = new int[-1]; System.out.println(a.length); });
        show("cast", () -> { Object o = "text"; Integer i = (Integer) o; System.out.println(i); });
        show("array-store", () -> { Object[] a = new String[1]; a[0] = Integer.valueOf(1); });
        show("parse-int-bad", () -> System.out.println(Integer.parseInt("x")));
        show("parse-int-big", () -> System.out.println(Integer.parseInt("999999999999")));
        show("parse-long-bad", () -> System.out.println(Long.parseLong("12x")));
        show("char-at-high", () -> System.out.println("abc".charAt(3)));
        show("char-at-neg", () -> System.out.println("abc".charAt(-1)));
        show("list-get", () -> System.out.println(List.of(1).get(3)));
        show("list-get-neg", () -> System.out.println(List.of(1).get(-1)));
        show("empty-iterator", () -> System.out.println(List.<Integer>of().iterator().next()));
        show("list-iterator-end", () -> {
            List<Integer> l = new ArrayList<>(List.of(4, 5));
            Iterator<Integer> it = l.iterator();
            it.next();
            it.next();
            it.next();
        });
        show("concurrent-mod", () -> {
            List<Integer> l = new ArrayList<>(List.of(1, 2, 3));
            for (Integer v : l) {
                System.out.println("saw " + v);
                l.remove(0);
            }
        });
        show("unsupported-list-of", () -> List.of(1, 2).add(3));
        show("unsupported-clear", () -> List.of(1).clear());
        show("iterator-remove-fresh", () -> {
            Iterator<Integer> it = List.of(1).iterator();
            it.remove();
        });
        show("iterator-remove-twice", () -> {
            Iterator<Integer> it = new ArrayList<>(List.of(1, 2)).iterator();
            it.next();
            it.remove();
            it.remove();
        });
        System.out.println("end");
    }
}
