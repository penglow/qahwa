// JLS: 15.17.2-200#1, 15.17.2-200#3, 15.17.3-200, 15.17.3-220#1
// Tests: division truncates and remainder takes dividend sign
public class DivRemainderSigns {
    public static void main(String[] args) {
        int a = 7, b = -7, c = 2, d = -2;
        System.out.println(a / d);
        System.out.println(b / c);
        System.out.println(a % d);
        System.out.println(b % c);
        System.out.println(b % d);
    }
}
