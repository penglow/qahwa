// JLS: 5.2-100
// Tests: long constant does not narrow to int
public class BadLongConstantNarrow {
    public static void main(String[] args) {
        int i = 1L;
    }
}
