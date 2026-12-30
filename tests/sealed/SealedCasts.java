// Casts and instanceof among permitted types and unrelated values.
sealed interface Value permits Num, Text, Flag {}

record Num(int n) implements Value {
    int twice() { return n + n; }
}

final class Text implements Value {
    private final String body;
    Text(String body) { this.body = body; }
    String body() { return body; }
}

enum Flag implements Value { YES, NO }

class SealedCasts {
    static String classify(Value value) {
        if (value instanceof Num num) return "num " + num.twice();
        if (value instanceof Text text) return "text " + text.body();
        if (value instanceof Flag flag) return "flag " + flag;
        return "none";
    }

    static String tryNum(Value value) {
        try {
            Num num = (Num) value;
            return "num " + num.n();
        } catch (ClassCastException e) {
            return "not-num " + value.getClass().getSimpleName();
        }
    }

    static String fromObject(Object object) {
        if (object instanceof Value value) {
            return "value " + classify(value);
        }
        if (object instanceof String s) {
            return "string " + s.length();
        }
        return "other " + (object == null ? "null" : object.getClass().getSimpleName());
    }

    public static void main(String[] args) {
        Value[] values = { new Num(4), new Text("abc"), Flag.YES, new Num(-2) };
        for (Value value : values) {
            System.out.println(value.getClass().getSimpleName() + " -> " + classify(value) + " / " + tryNum(value));
        }
        Object[] mixed = { values[0], values[1], values[2], "xyz", Integer.valueOf(7), null, new Object() };
        for (Object object : mixed) {
            System.out.println(fromObject(object));
        }
        Value value = values[0];
        System.out.println("cast object=" + (Object) value);
        System.out.println("instanceof Num=" + (value instanceof Num));
        System.out.println("instanceof Text=" + (value instanceof Text));
        System.out.println("null instanceof Num=" + (null instanceof Num));
        Object no = null;
        Value none = (Value) no;
        System.out.println("null cast=" + none);
    }
}
