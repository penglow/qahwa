// JLS 4.9: two inherited methods with the same erasure but unrelated results.
class BadIntersectionIncompatible {
    interface A<T> { T get(); }
    interface B<T> { T get(); }
    public static void main(String[] args) {
        Object o = new Object();
        Object x = (A<?> & B<?>) o;
        System.out.println(x);
    }
}
