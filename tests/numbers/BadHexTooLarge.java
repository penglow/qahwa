// JLS: 3.10.1-760
// Tests: hex int literal over 32 bits
public class BadHexTooLarge {
    public static void main(String[] args) {
        System.out.println(0x1_0000_0000);
    }
}
