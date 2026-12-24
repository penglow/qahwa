// JLS: 4.2.2-400-B, 15.17.2-210#3
// Tests: int / zero throws after earlier output
public class IntDivByZero {
    public static void main(String[] args) {
        int a = 5, z = 0;
        System.out.println("before");
        System.out.println(a / z);
        System.out.println("after");
    }
}
