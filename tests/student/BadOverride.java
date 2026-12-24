// Uses: compile error: override with different return type
public class BadOverride {
    static class A { int size() { return 1; } }
    static class B extends A {
        String size() { return "1"; }
    }
    static int largest(int[] values) {
        int best = values[0];
        for (int v : values) {
            if (v > best) best = v;
        }
        return best;
    }

    static double average(int[] values) {
        double sum = 0;
        for (int v : values) {
            sum += v;
        }
        return values.length == 0 ? 0 : sum / values.length;
    }

    public static void main(String[] args) {
        System.out.println(new B().size());
    }
}
