// JLS: 15.28-200#2
// Tests: A long selector is rejected.
class BadLongSelector {
    public static void main(String[] args) {
        long n = 1;
        int v = switch (n) { default -> 0; };
    }
}
