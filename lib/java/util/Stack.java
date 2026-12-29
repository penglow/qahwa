package java.util;

public class Stack<E> extends Vector<E> {
    public Stack() { }

    public E push(E item) {
        addElement(item);
        return item;
    }
    public E pop() {
        E obj = peek(); //@85
        removeElementAt(size() - 1);
        return obj;
    }
    public E peek() {
        if (size() == 0) Fail.raise(new EmptyStackException(), ""); //@103
        return elementAt(size() - 1);
    }
    public boolean empty() {
        return size() == 0;
    }
    public int search(Object o) {
        for (int i = size() - 1; i >= 0; i--) {
            if (o == null ? elementData[i] == null : o.equals(elementData[i])) return size() - i;
        }
        return -1;
    }
}
