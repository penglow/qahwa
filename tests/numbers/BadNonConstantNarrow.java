// JLS: 5.2-100, 15.29-110-M
// Tests: non-final int to short
public class BadNonConstantNarrow {
    public static void main(String[] args) {
        int i = 1; short s = i;
    }
}
