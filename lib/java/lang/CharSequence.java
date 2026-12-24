package java.lang;

public interface CharSequence {
    char charAt(int a);
    default native boolean isEmpty();
    int length();
    CharSequence subSequence(int a, int b);
    String toString();
}
