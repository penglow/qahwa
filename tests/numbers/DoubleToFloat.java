// JLS: 5.1.3-330#1, 5.1.3-330#2
// Tests: double narrows to float with rounding, overflow and underflow
public class DoubleToFloat {
    public static void main(String[] args) {
        double a = 0.1, b = 1e300, c = -1e-300, d = 16777217;
        System.out.println((float) a);
        System.out.println((float) b);
        System.out.println((float) c);
        System.out.println((float) d);
    }
}
