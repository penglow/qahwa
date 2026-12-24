// Uses: instanceof patterns, Object, wrappers
public class InstanceofPatterns {
    static String describe(Object o) {
        if (o instanceof Integer i && i > 10) return "big " + i;
        if (o instanceof Integer i) return "int " + (i + 1);
        if (o instanceof String s) return "string of " + s.length();
        if (o instanceof int[] a) return "array " + a.length;
        if (!(o instanceof Double d)) return "other";
        return "double " + (d * 2);
    }
    public static void main(String[] args) {
        Object[] items = {5, 42, "hello", new int[3], 2.5, 'c', 7L};
        for (Object o : items) {
            System.out.println(describe(o));
        }
        Integer a = 127, b = 127, c = 1000, d = 1000;
        System.out.println(a == b);
        System.out.println(c == d);
        System.out.println(c.equals(d));
        System.out.println(Integer.MAX_VALUE + 1);
        System.out.println(Long.MIN_VALUE);
        System.out.println(1.0 / 0 + " " + 0.0 / 0 + " " + -7 / 2 + " " + -7 % 2);
    }
}
