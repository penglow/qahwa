// JLS: 14.22-300-R.1
// Tests: The body of while (false) is unreachable.
class BadWhileFalse {
    public static void main(String[] args) {
        while (false) { System.out.println(1); }
    }
}
