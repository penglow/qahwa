// JLS: 3.10.1-820
// Tests: long literals in all bases
public class LongLiteralBases {
    public static void main(String[] args) {
        System.out.println(9223372036854775807L);
        System.out.println(-9223372036854775808L);
        System.out.println(0xffff_ffff_ffff_ffffL);
        System.out.println(0x8000000000000000L);
        System.out.println(01000000000000000000000L);
        System.out.println(0b1_0L);
        System.out.println(5l);
    }
}
