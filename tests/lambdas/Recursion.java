import java.util.function.*;

/** Recursion through fields, this, array cells and a fixed point interface. */
class Recursion {
    static IntUnaryOperator fact;
    static IntBinaryOperator gcd;
    static IntUnaryOperator even;
    static IntUnaryOperator odd;
    static {
        fact = n -> n <= 1 ? 1 : n * fact.applyAsInt(n - 1);
        gcd = (a, b) -> b == 0 ? a : gcd.applyAsInt(b, a % b);
        even = n -> n == 0 ? 1 : odd.applyAsInt(n - 1);
        odd = n -> n == 0 ? 0 : even.applyAsInt(n - 1);
    }
    IntUnaryOperator countdown;
    IntUnaryOperator fieldRec;
    Recursion() {
        countdown = n -> n == 0 ? 0 : 1 + this.countdown.applyAsInt(n - 1);
    }
    int setFieldAndRun(int depth) {
        fieldRec = n -> n <= 0 ? 100 : this.fieldRec.applyAsInt(n - 1) + 1;
        return fieldRec.applyAsInt(depth);
    }
    interface Rec<T> { T call(Rec<T> self, T x); }
    static class Fib {
        int calls;
        String at(int i) {
            calls++;
            return i < 2 ? "" + i : "" + (Integer.parseInt(at(i - 1)) + Integer.parseInt(at(i - 2)));
        }
    }
    static int direct(int n) { return n <= 0 ? 0 : direct(n - 1) + 1; }
    public static void main(String[] args) {
        System.out.println(fact.applyAsInt(0) + " " + fact.applyAsInt(5) + " " + fact.applyAsInt(7));
        System.out.println(gcd.applyAsInt(48, 18) + " " + gcd.applyAsInt(17, 5));
        System.out.println(new Recursion().countdown.applyAsInt(100));
        System.out.println(even.applyAsInt(10) + " " + odd.applyAsInt(9) + " " + even.applyAsInt(7));
        IntUnaryOperator[] mem = new IntUnaryOperator[2];
        mem[0] = n -> n <= 0 ? 0 : n + mem[0].applyAsInt(n - 1);
        System.out.println(mem[0].applyAsInt(10));
        Rec<Integer> sum = (self, n) -> n == 0 ? 0 : n + self.call(self, n - 1);
        System.out.println(sum.call(sum, 6));
        Rec<String> rev = (self, s) -> s.length() <= 1 ? s : self.call(self, s.substring(1)) + s.charAt(0);
        System.out.println(rev.call(rev, "abcde"));
        Fib fib = new Fib();
        System.out.println(fib.at(6) + " calls " + fib.calls);
        class Holder { IntUnaryOperator f; }
        Holder h = new Holder();
        h.f = n -> n <= 1 ? 1 : n * h.f.applyAsInt(n - 1);
        System.out.println(h.f.applyAsInt(6));
        System.out.println(new Recursion().setFieldAndRun(4));
        IntUnaryOperator callsDirect = n -> direct(n) + n;
        System.out.println(callsDirect.applyAsInt(5));
        Rec<Integer> ack = (self, n) -> n < 2 ? n + 1 : 0;
        System.out.println(ack.call(ack, 4));
    }
}
