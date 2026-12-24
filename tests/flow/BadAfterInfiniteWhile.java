// JLS: 14.22-300-R-A
// Tests: Nothing is reachable after while (true) without break.
class BadAfterInfiniteWhile {
    public static void main(String[] args) {
        while (true) { }
        System.out.println(1);
    }
}
