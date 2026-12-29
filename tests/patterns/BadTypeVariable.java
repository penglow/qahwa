// JLS 5.7, 15.20.2: testing conversion from Object to a type variable is not allowed.
class BadTypeVariable<T> {
    boolean isT(Object o) {
        return o instanceof T t;
    }
}
