// JLS: 4.2.1-100-A, 4.2.1-100-B, 4.2.1-100-C, 4.2.1-100-D, 4.2.1-100-E
// Tests: extreme values of the integral types
public class IntegralRanges {
    public static void main(String[] args) {
        System.out.println((byte) 127);
        System.out.println((byte) -128);
        System.out.println((short) 32767);
        System.out.println((short) -32768);
        System.out.println(2147483647);
        System.out.println(-2147483648);
        System.out.println(-9223372036854775808L);
        System.out.println((int) '\uffff');
    }
}
