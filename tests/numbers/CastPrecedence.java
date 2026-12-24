// JLS: 15.16-320
// Tests: cast binds tighter than binary operators
public class CastPrecedence {
    public static void main(String[] args) {
        double d = 7.9;
        System.out.println((int) d * 2);
        System.out.println((int) (d * 2));
        System.out.println((byte) -d);
        System.out.println((double) 7 / 2);
    }
}
