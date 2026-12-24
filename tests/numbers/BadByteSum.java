// JLS: 5.2-100, 5.6-500#1
// Tests: byte sum is int
public class BadByteSum {
    public static void main(String[] args) {
        byte a = 1, b = 2; byte c = a + b;
    }
}
