/** Unboxing happens when its operand is needed, after the operand itself was evaluated. */
class OrderOfWork {
    static Integer say(Integer x) { System.out.println("say " + x); return x; }
    static Integer[] row() { System.out.println("row"); return new Integer[] {5, 6}; }
    static void two(int a, Object b) { System.out.println("two " + a + " " + b); }
    public static void main(String[] args) {
        int x = say(1) + say(2) * say(3);
        System.out.println(x);
        row()[say(1)] += say(4);
        System.out.println(row()[say(0)]++);
        two(say(7), say(8));
        System.out.println(say(1) < say(2) && say(3) > say(4));
        Integer y = 3;
        y = y++ + ++y;
        System.out.println(y);
        two(say(9), say(null));
        two(say(null), say(10));
    }
}
