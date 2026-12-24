// JLS: 5.2-100
// Tests: method arguments do not narrow constants
public class BadArgumentNarrowing {
    static void f(byte b) { }
    public static void main(String[] args) {
        f(1);
    }
}
