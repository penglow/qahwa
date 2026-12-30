import java.math.BigInteger;
import java.util.Arrays;

class Bytes {
    public static void main(String[] args) {
        System.out.println(Arrays.toString(BigInteger.valueOf(128).toByteArray()));
        System.out.println(Arrays.toString(BigInteger.valueOf(-129).toByteArray()));
        System.out.println(new BigInteger(new byte[] {1, 2, 3, 4}));
        System.out.println(new BigInteger(new byte[] {1, 2, 3, 4}, 1, 2));
        System.out.println(new BigInteger(-1, new byte[] {1, 0}));
        System.out.println(new BigInteger(1, new byte[] {0, 0, 5}, 2, 1));
    }
}
