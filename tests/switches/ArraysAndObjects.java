// Array selectors, array type patterns and Object patterns.
class ArraysAndObjects {
    static int ints(int[] values) {
        return switch (values) {
            case int[] a -> a.length;
        };
    }

    static String text(String[] words) {
        return switch (words) {
            case String[] a -> "words:" + a.length;
        };
    }

    static String describe(Object value) {
        return switch (value) {
            case null -> "null";
            case int[] a -> "int:" + a.length;
            case String[][] matrix -> "matrix:" + matrix.length;
            case String[] a -> "strings:" + a.length;
            case Object[] a -> "objects:" + a.length;
            default -> "single:" + value.getClass().getSimpleName();
        };
    }

    static String onlyObjects(Object[] items) {
        return switch (items) {
            case Object[] a -> "count=" + a.length;
        };
    }

    public static void main(String[] args) {
        System.out.println(ints(new int[] { 1, 2, 3 }) + " " + ints(new int[0]));
        System.out.println(text(new String[] { "a", "b" }));
        Object[] values = {
            null, new int[] { 1 }, new String[] { "a" }, new String[][] { { "x" } },
            new Object[] { 1, 2 }, "text", Integer.valueOf(4), new long[] { 1, 2 }
        };
        for (Object value : values) {
            System.out.println(describe(value));
        }
        System.out.println(onlyObjects(new Object[] { "a", "b" }));
        System.out.println("is int array=" + (values[1] instanceof int[]));
        Object array = new String[2];
        if (array instanceof String[] strings && strings.length == 2) {
            System.out.println("instanceof String[] length=" + strings.length);
        }
    }
}
