// JLS: 14.22-300-T.1
// Tests: The body of a for loop with a false condition is unreachable.
class BadForFalse {
    public static void main(String[] args) {
        for (; false; ) { System.out.println(1); }
    }
}
