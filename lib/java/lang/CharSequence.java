package java.lang;

public interface CharSequence {
    char charAt(int a);
    default boolean isEmpty() {
        return length() == 0;
    }
    int length();
    CharSequence subSequence(int a, int b);
    String toString();
    default IntStream chars() {
        return new Ints(new Source.Characters(this));
    }
}
