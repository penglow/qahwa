import java.math.BigInteger;

class Bits {
    public static void main(String[] args) {
        BigInteger a = new BigInteger("123456789abcdef", 16);
        BigInteger b = new BigInteger("fedcba987654321", 16);
        System.out.println(a.and(b).toString(16));
        System.out.println(a.or(b).toString(16));
        System.out.println(a.xor(b).toString(16));
        System.out.println(a.not());
        System.out.println(a.testBit(8) + " " + a.setBit(0) + " " + a.clearBit(1) + " " + a.flipBit(2));
        System.out.println(a.bitLength() + " " + a.bitCount() + " " + a.getLowestSetBit());
        System.out.println(a.shiftLeft(13) + " " + a.shiftRight(7));
        System.out.println(a.negate().shiftRight(3));
    }
}
