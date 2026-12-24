// JLS: 14.11.1-230
// Tests: A case constant must be a constant expression.
class BadNonConstantCase {
    public static void main(String[] args) {
        int k = 1;
        switch (args.length) { case k -> System.out.println(1); default -> { } }
    }
}
