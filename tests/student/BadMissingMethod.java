// Uses: compile error: interface method not implemented
public class BadMissingMethod {
    interface Greeter { void greet(); void part(); }
    static class Hi implements Greeter {
        public void greet() { System.out.println("hi"); }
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
        new Hi().greet();
    }
}
