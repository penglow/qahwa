// Type patterns in switch over Object, with null and a fallback.
class ObjectPatterns {
    static String kind(Object value) {
        return switch (value) {
            case null -> "null";
            case String s when s.isEmpty() -> "empty";
            case String s -> "string:" + s.length();
            case Integer i when i < 0 -> "negative";
            case Integer i -> "int:" + i;
            case int[] a -> "ints:" + a.length;
            case String[] a -> "strings:" + a.length;
            default -> "other:" + value.getClass().getSimpleName();
        };
    }

    static String oldStyle(Object value) {
        switch (value) {
            case null:
                return "nothing";
            case String s:
                return "s=" + s;
            case Integer i:
                return "i=" + i;
            default:
                return "?";
        }
    }

    public static void main(String[] args) {
        Object[] values = {
            null, "", "abc", 0, 7, -3, new int[] { 1, 2 }, new String[] { "a" },
            new long[1], "x"
        };
        for (Object value : values) {
            System.out.println(kind(value) + " | " + oldStyle(value));
        }
        Object text = "hello";
        if (text instanceof String s && s.length() > 3) {
            System.out.println("long string " + s.toUpperCase());
        }
        System.out.println("not string=" + (text instanceof Integer));
        Object number = Integer.valueOf(5);
        System.out.println("number pattern=" + (number instanceof Integer i && i == 5));
    }
}
