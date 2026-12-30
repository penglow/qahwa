import java.math.BigInteger;

class Radix {
    public static void main(String[] args) {
        BigInteger n = new BigInteger("deadbeefcafebabe", 16);
        for (int r = 2; r <= 36; r++) System.out.println(r + " " + n.toString(r));
        System.out.println(new BigInteger(n.toString(36), 36));
        System.out.println(n.pow(3));
    }
}
