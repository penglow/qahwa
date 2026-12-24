// JLS: 14.11.1-300-C
// Tests: A case constant must fit the byte selector.
class BadCaseOutOfRange {
    public static void main(String[] args) {
        byte b = 1;
        switch (b) { case 200 -> System.out.println(1); default -> { } }
    }
}
