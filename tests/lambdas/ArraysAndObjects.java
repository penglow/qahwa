import java.util.*;
import java.util.function.*;

/** Arrays, Collections and Objects helpers that take lambdas and method references. */
class ArraysAndObjects {
    public static void main(String[] args) {
        String[] names = new String[4];
        Arrays.setAll(names, i -> {
            System.out.print("s" + i + " ");
            return "v" + i;
        });
        System.out.println("-> " + Arrays.toString(names));
        int[] ints = new int[3];
        Arrays.setAll(ints, i -> {
            System.out.print("i" + i + " ");
            return i * i;
        });
        System.out.println("-> " + Arrays.toString(ints));
        long[] longs = new long[3];
        Arrays.setAll(longs, i -> {
            System.out.print("l" + i + " ");
            return i + 10L;
        });
        System.out.println("-> " + Arrays.toString(longs));
        double[] doubles = new double[3];
        Arrays.setAll(doubles, i -> {
            System.out.print("d" + i + " ");
            return i / 2.0;
        });
        System.out.println("-> " + Arrays.toString(doubles));
        String[] src = {"bb", "a", "ccc", "dd", "e"};
        String[] whole = src.clone();
        Arrays.sort(whole, (x, y) -> x.length() - y.length());
        System.out.println(Arrays.toString(whole));
        String[] part = src.clone();
        Arrays.sort(part, 1, 4, (x, y) -> y.compareTo(x));
        System.out.println(Arrays.toString(part));
        String[] middle = {"p", "q", "r", "s"};
        Arrays.sort(middle, 1, 3, Comparator.reverseOrder());
        System.out.println(Arrays.toString(middle));
        String[] empty = {"z"};
        Arrays.sort(empty, 0, 0, Comparator.reverseOrder());
        System.out.println(Arrays.toString(empty));
        int[] nums = {5, 2, 4, 1, 3};
        Arrays.sort(nums, 1, 4);
        System.out.println(Arrays.toString(nums));
        Arrays.sort(nums);
        System.out.println(Arrays.toString(nums));
        int[] calls = {0};
        String made = Objects.requireNonNullElseGet("given", () -> {
            calls[0]++;
            return "supplied";
        });
        System.out.println(made + " calls " + calls[0]);
        String supplied = Objects.requireNonNullElseGet(null, () -> {
            calls[0]++;
            return "fallback";
        });
        System.out.println(supplied + " calls " + calls[0]);
        try {
            String none = Objects.requireNonNullElseGet(null, () -> null);
            System.out.println("unexpected " + none);
        } catch (NullPointerException e) {
            System.out.println("elseGet null -> " + e.getClass().getSimpleName());
        }
        String kept = Objects.requireNonNull("kept", () -> {
            calls[0]++;
            return "msg";
        });
        System.out.println(kept + " calls " + calls[0]);
        try {
            Objects.requireNonNull(null, () -> {
                calls[0]++;
                return "custom message";
            });
        } catch (NullPointerException e) {
            System.out.println("nonNull -> " + e.getMessage() + " calls " + calls[0]);
        }
        try {
            Objects.requireNonNull(null, () -> {
                calls[0]++;
                return null;
            });
        } catch (NullPointerException e) {
            System.out.println("nonNull null msg -> " + e.getMessage() + " calls " + calls[0]);
        }
        List<String> list = new ArrayList<>(List.of("ccc", "a", "bb", "dd", "e"));
        Collections.sort(list, (x, y) -> x.length() - y.length());
        System.out.println(list);
        LinkedList<String> linked = new LinkedList<>(List.of("b", "c", "a"));
        Collections.sort(linked, Comparator.naturalOrder());
        System.out.println(linked);
        Collections.sort(linked, Comparator.reverseOrder());
        System.out.println(linked);
        List<String> words = List.of("alpha", "beta", "gamma");
        String[] array = words.toArray(String[]::new);
        System.out.println(array.length + " " + Arrays.toString(array) + " " + array.getClass().getSimpleName());
        List<String> emptyList = new ArrayList<>();
        String[] none = emptyList.toArray(String[]::new);
        System.out.println(none.length + " " + none.getClass().getSimpleName());
        List<String> withNull = new ArrayList<>(Arrays.asList("x", null, "y"));
        String[] nulls = withNull.toArray(String[]::new);
        System.out.println(nulls.length + " " + Arrays.toString(nulls));
        String[] explicit = words.toArray(new String[0]);
        System.out.println(Arrays.equals(array, explicit) + " " + (explicit.getClass() == array.getClass()));
        LinkedList<String> ll = new LinkedList<>(List.of("one", "two"));
        String[] fromList = ll.toArray(String[]::new);
        System.out.println(Arrays.toString(fromList));
    }
}
