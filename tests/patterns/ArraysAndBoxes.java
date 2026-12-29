// Pattern matching with arrays, interfaces and boxed primitives (JLS 15.20.2).
class ArraysAndBoxes {
    interface Named {
        String name();
    }

    interface Aged {
        int age();
    }

    static class Person implements Named, Aged {
        public String name() {
            return "Ada";
        }
        public int age() {
            return 36;
        }
    }

    static class Worker implements Runnable {
        public void run() { System.out.print(""); }
    }

    static String arrays(Object o) {
        if (o instanceof String[] a) {
            return "strings:" + a.length + ":" + a[0];
        }
        if (o instanceof int[] a) {
            return "ints:" + a.length + ":" + a[0];
        }
        if (o instanceof Object[] a) {
            return "objects:" + a.length;
        }
        if (o instanceof int[][] a) {
            return "matrix:" + a.length;
        }
        return "none";
    }

    static String boxes(Object o) {
        if (o instanceof Integer i && i > 3) {
            return "big-int:" + (i + 1);
        }
        if (o instanceof Integer i) {
            return "small-int:" + i;
        }
        if (o instanceof Long l && l == 9L) {
            return "long:" + l;
        }
        if (o instanceof Character c && c == 'x') {
            return "char:x";
        }
        if (o instanceof Boolean b && b) {
            return "bool:true";
        }
        if (o instanceof Number n) {
            return "number";
        }
        return "none";
    }

    static String interfaces(Object o) {
        if (o instanceof Aged a && a.age() > 30) {
            // The interface test narrows before calling age().
            return "older:" + a.age();
        }
        if (o instanceof Named n) {
            return "named:" + n.name();
        }
        if (o instanceof Runnable r) {
            r.run();
            return "runnable";
        }
        if (o instanceof Aged a) {
            return "aged:" + a.age();
        }
        return "none";
    }

    static String covariant() {
        Object[] objs = new String[]{"a", "b"};
        Object o = objs;
        String out = (o instanceof String[] s) + " " + (objs instanceof String[] s2) + " " + (o instanceof Object[] a);
        return objs instanceof String[] s3 ? out + " " + s3[1] : out;
    }

    public static void main(String[] args) {
        System.out.println(arrays(new String[]{"hi"}));
        System.out.println(arrays(new int[]{4, 5}));
        System.out.println(arrays(new Object[]{1, 2, 3}));
        System.out.println(arrays(new int[][]{{1}, {2}}));
        System.out.println(arrays(null) + " " + arrays("text"));
        System.out.println(boxes(Integer.valueOf(7)) + " " + boxes(Integer.valueOf(2)));
        System.out.println(boxes(Long.valueOf(9)) + " " + boxes(Character.valueOf('x')));
        System.out.println(boxes(Boolean.TRUE) + " " + boxes(Double.valueOf(1.5)) + " " + boxes(null));
        System.out.println(interfaces(new Person()) + " " + interfaces(new Worker()));
        System.out.println(interfaces("chars") + " " + interfaces(null));
        System.out.println(covariant());
    }
}
