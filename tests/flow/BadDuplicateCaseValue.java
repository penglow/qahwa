// JLS: 14.11.1-270-A
// Tests: A char and an int case constant of equal value are duplicates.
class BadDuplicateCaseValue {
    public static void main(String[] args) {
        char c = 'a';
        switch (c) { case 'a' -> System.out.println(1); case 97 -> System.out.println(2); default -> { } }
    }
}
