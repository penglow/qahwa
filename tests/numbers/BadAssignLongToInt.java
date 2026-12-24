// JLS: 15.26.1-100
// Tests: long to int without cast
public class BadAssignLongToInt {
    public static void main(String[] args) {
        long l = 1; int i = l;
    }
}
