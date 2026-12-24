// JLS: 15.29-110, 15.29-110-A, 15.29-110-B, 15.29-110-C#1, 15.29-110-D, 15.29-110-E, 15.29-110-F, 15.29-110-G, 15.29-110-H, 15.29-110-J, 15.29-110-K
// Tests: constant expressions wrap and round like run time
public class ConstantFolding {
    public static void main(String[] args) {
        System.out.println(2147483647 + 1);
        System.out.println(1000000 * 1000000);
        System.out.println(1000000L * 1000000);
        System.out.println((byte) 200);
        System.out.println((int) 1e99);
        System.out.println(1.0 / 0);
        System.out.println(-2147483648 / -1);
        System.out.println(1 << 33);
        System.out.println('a' + 1);
        System.out.println((char) 98);
        System.out.println(true ? 1 : 2.0);
        System.out.println(100 > 50 && 1 != 2);
    }
}
