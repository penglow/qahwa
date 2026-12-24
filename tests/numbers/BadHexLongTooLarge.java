// JLS: 3.10.1-860
// Tests: hex long literal over 64 bits
public class BadHexLongTooLarge {
    public static void main(String[] args) {
        System.out.println(0x1_0000_0000_0000_0000L);
    }
}
