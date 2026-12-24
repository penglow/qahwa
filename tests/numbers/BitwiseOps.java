// JLS: 15.22.1-200, 15.22.1-210, 15.22.1-220, 15.15.5-200#1, 15.15.5-200#2
// Tests: bitwise operators and complement
public class BitwiseOps {
    public static void main(String[] args) {
        int a = 12, b = 10;
        long l = 1L << 40;
        System.out.println(a & b);
        System.out.println(a | b);
        System.out.println(a ^ b);
        System.out.println(~a);
        System.out.println(~'a');
        System.out.println(l | -1);
        System.out.println(l & -1);
    }
}
