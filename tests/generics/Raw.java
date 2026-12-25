/** JLS 4.8, 5.1.9: raw types and unchecked conversions. */
@SuppressWarnings({"unchecked", "rawtypes"})
class Raw {
    static class Cell<T extends Comparable<T>> {
        T v;
        T get() { return v; }
        Cell<T> put(T x) { v = x; return this; }
        static String hi() { return "hi"; }
    }
    static class Sub extends Cell { Object more() { return get() + "+" + v; } }
    static class Real<T> extends Cell<Integer> { T extra; }
    static int len(Cell<String> c) { return c.get().length(); }

    public static void main(String[] args) {
        Cell raw = new Cell();
        raw.put("abc").put(5);
        Comparable c = raw.get();
        System.out.println(c + " " + c.compareTo(4) + " " + Cell.hi());
        raw.v = "text";
        Cell<String> s = raw;
        System.out.println(len(s) + len(raw) + s.v);
        Sub sub = new Sub();
        sub.put("z");
        System.out.println(sub.more());
        Real real = new Real();
        real.put(8);
        real.extra = "e";
        System.out.println(real.v + "" + real.extra);
        Cell[] many = new Cell[2];
        many[0] = s;
        Cell<String>[] typed = many;
        System.out.println(typed[0].get().charAt(1) + " " + (raw instanceof Cell) + " " + (((Object) raw) instanceof Cell<?>));
        Cell<?> any = raw;
        Cell<String> back = (Cell<String>) any;
        System.out.println(back.v + " " + new Raw.Cell<Integer>().put(1).v);
    }
}
