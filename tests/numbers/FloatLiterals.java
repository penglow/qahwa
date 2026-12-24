// JLS: 3.10.2-120#1, 3.10.2-130#1, 3.10.2-290
// Tests: floating literal forms and zero
public class FloatLiterals {
    public static void main(String[] args) {
        System.out.println(1.);
        System.out.println(.5);
        System.out.println(1e3);
        System.out.println(1_0.2_5e1_0);
        System.out.println(3.5f);
        System.out.println(2D);
        System.out.println(0x1.8p1);
        System.out.println(0x.1P4f);
        System.out.println(0.0e999);
        System.out.println(-0.0f);
        System.out.println(100.0);
        System.out.println(1.0e7);
        System.out.println(1.0e-4);
        System.out.println(0.1f);
        System.out.println(0.1);
        System.out.println(1.0/3);
        System.out.println(1.0f/3);
        System.out.println(4.9e-324);
        System.out.println(1.4e-45f);
        System.out.println(3.4028235e38f);
        System.out.println(1.7976931348623157e308);
    }
}
