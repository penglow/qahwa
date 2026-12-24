// JLS: 15.17.2-300-A, 15.17.2-300-B, 15.17.2-300-F#1, 15.17.2-300-G#1, 15.17.3-400#1
// Tests: floating division by zero gives infinity or NaN
public class FloatDivByZero {
    public static void main(String[] args) {
        System.out.println(1.0 / 0);
        System.out.println(-1.0 / 0);
        System.out.println(1.0 / -0.0);
        System.out.println(0.0 / 0);
        System.out.println(1f / 0f);
        System.out.println(1.0 % 0);
        System.out.println(1 / 0.0f);
    }
}
