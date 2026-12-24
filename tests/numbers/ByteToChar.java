// JLS: 5.1.3-200
// Tests: byte to char widens then narrows
public class ByteToChar {
    public static void main(String[] args) {
        byte b = -2;
        System.out.println((int) (char) b);
        System.out.println((short) (char) 40000);
    }
}
