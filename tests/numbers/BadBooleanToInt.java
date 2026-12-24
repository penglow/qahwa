// JLS: 15.16-310
// Tests: boolean cannot be cast to int
public class BadBooleanToInt {
    public static void main(String[] args) {
        boolean b = true; System.out.println((int) b);
    }
}
