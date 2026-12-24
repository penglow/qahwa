// JLS: 3.10.1-720, 4.2.1-100-C
// Tests: int literals in all bases with underscores
public class IntLiteralBases {
    public static void main(String[] args) {
        System.out.println(1_000_000);
        System.out.println(0x7fff_ffff);
        System.out.println(0xffff_ffff);
        System.out.println(0b1010_1010);
        System.out.println(017);
        System.out.println(0_7);
        System.out.println(0X8000_0000);
        System.out.println(020000000000);
        System.out.println(0B11);
        System.out.println(-2147483648);
        System.out.println(1__2);
    }
}
