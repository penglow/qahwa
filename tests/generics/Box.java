/** JLS 8.1.2, 4.5: generic classes, members seen through type arguments, `T` in fields and methods. */
class Box<T> {
    private T value;
    static int made;
    Box(T value) { this.value = value; made++; }
    T get() { return value; }
    void set(T value) { this.value = value; }
    Box<T> copy() { return new Box<T>(value); }
    <R> Box<R> with(R other) { return new Box<>(other); }
    boolean same(Box<?> other) { return value.equals(other.value); }
    @Override public String toString() { return "[" + value + "]"; }

    static class Pair<A, B> extends Box<A> {
        final B second;
        Pair(A a, B b) { super(a); second = b; }
        Pair<B, A> swap() { return new Pair<>(second, get()); }
        public String toString() { return "(" + get() + ", " + second + ")"; }
    }

    public static void main(String[] args) {
        Box<String> s = new Box<>("text");
        System.out.println(s.get().length() + " " + s.value.charAt(0) + " " + s);
        s.set("longer text");
        System.out.println(s.copy().get().length() + " " + s.same(new Box<>("longer text")));
        Box<Integer> i = new Box<>(5);
        int x = i.get() + 1;
        i.set(i.get() * x);
        i.value++;
        i.value += 2;
        System.out.println(i + " " + i.value + " " + (i.get() > 3));
        Pair<String, Integer> p = new Pair<>("k", 9);
        Pair<Integer, String> q = p.swap();
        int n = q.get() + p.second;
        String t = q.second + p.get();
        System.out.println(p + " " + q + " " + n + " " + t);
        Box<Box<Box<Character>>> deep = new Box<>(new Box<>(new Box<>('d')));
        char c = deep.get().get().get();
        System.out.println(c + " " + deep + " " + s.with(3.5).get() / 2 + " " + made);
        Box<int[]> row = new Box<>(new int[] {4, 5});
        row.get()[1]++;
        System.out.println(row.get()[1] + row.get().length);
        Box<?> any = p;
        Object o = any.get();
        System.out.println(o);
    }
}
