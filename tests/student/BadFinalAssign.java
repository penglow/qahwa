// Uses: compile error: assign to final field
public class BadFinalAssign {
    static class Box {
        final int v = 1;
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
        Box b = new Box();
        b.v = 2;
        System.out.println(b.v);
    }
}
