// JLS: 14.22-300-S-A
// Tests: Nothing is reachable after do while (true) without break.
class BadAfterInfiniteDo {
    public static void main(String[] args) {
        do { } while (true);
        System.out.println(1);
    }
}
