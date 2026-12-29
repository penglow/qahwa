// Pattern matching with generic types, wildcards, raw types and type variables (JLS 5.7, 15.20.2).
import java.util.ArrayList;
import java.util.List;

class Generics {
    static String lists(Object o) {
        if (o instanceof List<?> l) {
            return "list:" + l.size();
        }
        if (o instanceof ArrayList<?> a) {
            return "arraylist:" + a.size();
        }
        return "none";
    }

    static String typedList(List<String> list) {
        if (list instanceof ArrayList<String> a) {
            a.add("added");
            return "typed:" + a.size() + ":" + a.get(0);
        }
        if (list instanceof ArrayList<?> a) {
            return "wild:" + a.size();
        }
        return "other";
    }

    static String wildList(List<?> list) {
        if (list instanceof ArrayList<?> a) {
            return "wild-array:" + a.size();
        }
        if (list instanceof List<?> l) {
            return "wild-list:" + l.size();
        }
        return "none";
    }

    static String rawList(Object o) {
        if (o instanceof List l) {
            return "raw:" + l.size();
        }
        return "none";
    }

    static <T> String fromTypeVar(T value) {
        if (value instanceof String s) {
            return "str:" + s;
        }
        if (value instanceof Integer n && n > 1) {
            return "int:" + n;
        }
        return "other";
    }

    static <T extends Number> int number(T value) {
        if (value instanceof Integer i) {
            return i + 10;
        }
        if (value instanceof Double d) {
            return (int) (d * 2);
        }
        return -1;
    }

    static class Box<T> {
        final T value;
        Box(T value) {
            this.value = value;
        }
        String check() {
            if (value instanceof String s) {
                return "s" + s;
            }
            if (value instanceof List<?> l) {
                return "l" + l.size();
            }
            return "?";
        }
    }

    public static void main(String[] args) {
        ArrayList<String> words = new ArrayList<>();
        words.add("one");
        List<String> asList = words;
        List<Integer> nums = new ArrayList<>();
        nums.add(Integer.valueOf(3));
        System.out.println(lists(words) + " " + lists(Integer.valueOf(1)));
        System.out.println(typedList(asList));
        System.out.println(wildList(asList) + " " + wildList(nums));
        System.out.println(rawList(words));
        System.out.println(fromTypeVar("text") + " " + fromTypeVar(Integer.valueOf(5)) + " " + fromTypeVar(Boolean.TRUE));
        System.out.println(number(Integer.valueOf(4)) + " " + number(Double.valueOf(2.5)));
        System.out.println(new Box<String>("boxed").check());
        System.out.println(new Box<List<String>>(asList).check());
        System.out.println(new Box<Integer>(Integer.valueOf(1)).check());
    }
}
