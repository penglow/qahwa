package java.util;

public class Stack<E> extends Vector<E> {
    public Stack() { }

    public E push(E item) {
        addElement(item);
        return item;
    }
    public E pop() {
        int n = size();
        E obj = peek(); //@85
        removeElementAt(n - 1);
        return obj;
    }
    public E peek() {
        int n = size();
        if (n == 0) Fail.raise(new EmptyStackException(), ""); //@103
        return elementAt(n - 1);
    }
    public boolean empty() {
        return size() == 0;
    }
    public int search(Object o) {
        int i = lastIndexOf(o);
        return i < 0 ? -1 : size() - i;
    }
}
