// The null reference never matches a type pattern (JLS 14.30.2, 15.20.2).
class NullChecks {
    interface Marker {
    }

    static class Item implements Marker {
    }

    static String basics() {
        Object o = null;
        String out = "";
        if (o instanceof String s) {
            out += "string";
        }
        if (o instanceof Object x) {
            out += "object";
        }
        if (o instanceof String[] a) {
            out += "array";
        }
        if (o instanceof int[] a) {
            out += "ints";
        }
        if (o instanceof Marker m) {
            out += "marker";
        }
        if (o instanceof Integer i) {
            out += "integer";
        }
        return out.length() == 0 ? "none matched" : out;
    }

    static String typedNulls() {
        String s = null;
        Integer n = null;
        int[] a = null;
        Item item = null;
        return (s instanceof CharSequence c) + " " + (n instanceof Number x) + " " + (a instanceof int[] p)
            + " " + (item instanceof Marker m);
    }

    static String inConditions(Object o) {
        String out = "";
        if (o instanceof String s && s.length() > 0) {
            out += "and";
        }
        if (!(o instanceof String s) || s.isEmpty()) {
            out += "or";
        }
        out += " " + (o instanceof String s ? "yes" : "no");
        out += " " + (!(o instanceof String s) ? "not" : "is");
        return out;
    }

    static String asString() {
        Object o = "null";
        Object n = null;
        String a = o instanceof String s ? "match:" + s.length() : "no";
        String b = n instanceof String s ? "match" : "no";
        return a + " " + b;
    }

    static String inLoop(Object o) {
        int n = 0;
        while (o instanceof String s) {
            n += s.length();
            o = null;
        }
        return "loop:" + n;
    }

    static String direct() {
        String s = null;
        boolean b = s instanceof String;
        boolean p = null instanceof String;
        return b + " " + p;
    }

    public static void main(String[] args) {
        System.out.println(basics());
        System.out.println(typedNulls());
        System.out.println(inConditions(null));
        System.out.println(inConditions(""));
        System.out.println(inConditions("abc"));
        System.out.println(asString());
        System.out.println(inLoop(null));
        System.out.println(inLoop("xy"));
        System.out.println(direct());
    }
}
