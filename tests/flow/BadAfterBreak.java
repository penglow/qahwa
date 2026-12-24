// JLS: 14.22-100, 14.22-300-B.3
// Tests: A statement after break is unreachable.
class BadAfterBreak {
    public static void main(String[] args) {
        while (args.length == 0) { break; System.out.println(1); }
    }
}
