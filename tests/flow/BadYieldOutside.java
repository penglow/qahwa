// JLS: 14.21-300
// Tests: yield needs an enclosing switch expression.
class BadYieldOutside {
    public static void main(String[] args) {
        switch (args.length) { default -> { yield 1; } }
    }
}
