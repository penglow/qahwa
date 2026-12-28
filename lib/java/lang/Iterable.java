package java.lang;

public interface Iterable<T> {
    java.util.Iterator<T> iterator();
    default void forEach(java.util.function.Consumer<? super T> action) {
        java.util.Objects.requireNonNull(action); //@73
        for (java.util.Iterator<T> it = iterator(); it.hasNext(); ) { T t = it.next(); //@74
            action.accept(t); //@75
        }
    }
}
