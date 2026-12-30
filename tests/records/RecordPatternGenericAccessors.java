// Record patterns call accessors, also in generic records; fields keep equals, hashCode and toString (JLS 8.10.3, 14.30.2).
class RecordPatternGenericAccessors {
    static StringBuilder log = new StringBuilder();

    record Box<T>(T value) {
        public T value() {
            log.append("Box.value ");
            return value;
        }
    }

    record Count(int x) {
        public int x() {
            log.append("Count.x ");
            return x + 100;
        }
    }

    record Text(String s) {
        public String s() {
            log.append("Text.s ");
            return s == null ? null : s.toUpperCase();
        }
    }

    record Num<T extends Number>(T value) {
        public T value() {
            log.append("Num.value ");
            return value;
        }
    }

    record Pair<A, B>(A first, B second) {
        public A first() {
            log.append("Pair.first ");
            return first;
        }

        public B second() {
            log.append("Pair.second ");
            return second;
        }
    }

    record Nested(Count count, Text text) {
        public Count count() {
            log.append("Nested.count ");
            return count;
        }

        public Text text() {
            log.append("Nested.text ");
            return text;
        }
    }

    public static void main(String[] args) {
        Box<String> bs = new Box<>("hello");
        Box<Integer> bi = new Box<>(5);
        System.out.println(bs + " " + bs.value());
        log.setLength(0);
        if (bs instanceof Box(String s)) {
            System.out.println("box string " + s + " calls [" + log + "]");
        }
        log.setLength(0);
        if (bs instanceof Box(var s)) {
            System.out.println("box var " + s.length() + " calls [" + log + "]");
        }
        log.setLength(0);
        if (bi instanceof Box(Integer n)) {
            System.out.println("box integer " + (n + 1) + " calls [" + log + "]");
        }
        Num<Integer> ni = new Num<>(7);
        log.setLength(0);
        if (ni instanceof Num(Integer n)) {
            System.out.println("num integer " + n + " calls [" + log + "]");
        }
        log.setLength(0);
        if (ni instanceof Num(var n)) {
            System.out.println("num var " + n.intValue() + " calls [" + log + "]");
        }
        Pair<Count, Text> pair = new Pair<>(new Count(1), new Text("abc"));
        log.setLength(0);
        if (pair instanceof Pair(Count(int x), Text(String s))) {
            System.out.println("pair " + x + " " + s + " calls [" + log + "]");
        }
        log.setLength(0);
        if (pair instanceof Pair(var a, var b)) {
            System.out.println("pair var " + a.x() + " " + b.s() + " calls [" + log + "]");
        }
        Count c = new Count(5);
        Text t = new Text("mixed");
        System.out.println(c + " " + c.x() + " " + c.hashCode() + " " + c.equals(new Count(5)));
        System.out.println(t + " " + t.s() + " " + t.hashCode() + " " + t.equals(new Text("mixed")));
        System.out.println(c.equals(new Count(105)));
        System.out.println(t.equals(new Text("MIXED")));
        Nested nested = new Nested(c, t);
        log.setLength(0);
        if (nested instanceof Nested(Count(int x), Text(String s))) {
            System.out.println("nested " + x + " " + s + " calls [" + log + "]");
        }
        log.setLength(0);
        if (nested instanceof Nested(Count(int x), Text(String s)) && x == 105) {
            System.out.println("condition " + s.length() + " calls [" + log + "]");
        }
        Object obj = new Text(null);
        log.setLength(0);
        boolean b1 = obj instanceof Text(String s1);
        boolean b2 = obj instanceof Text(String s2) && s2 == null;
        System.out.println(b1 + " " + b2 + " [" + log + "]");
    }
}
