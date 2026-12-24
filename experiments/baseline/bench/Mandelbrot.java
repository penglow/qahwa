// Arithmetic on doubles in nested loops.
public class Mandelbrot {
    static final int SIZE = 500;

    static int steps(double x, double y) {
        double a = 0;
        double b = 0;
        int n = 0;
        while (n < 200 && a * a + b * b <= 4) {
            double next = a * a - b * b + x;
            b = 2 * a * b + y;
            a = next;
            n++;
        }
        return n;
    }

    public static void main(String[] args) {
        long sum = 0;
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                sum += steps(3.0 * i / SIZE - 2, 2.0 * j / SIZE - 1);
            }
        }
        System.out.println(sum);
    }
}
