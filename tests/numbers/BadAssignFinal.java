// JLS: 15.26-410
// Tests: a final variable cannot be assigned again.
public class BadAssignFinal {
    public static void main(String[] args) {
        final int i = 1;
        i = 2;
    }
}
