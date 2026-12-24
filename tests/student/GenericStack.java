// Uses: generics, arrays, unchecked cast, exceptions
import java.util.*;
public class GenericStack {
    static class Stack<T> {
        private T[] items;
        private int size;
        @SuppressWarnings("unchecked")
        Stack() { items = (T[]) new Object[2]; }
        void push(T x) {
            if (size == items.length) items = Arrays.copyOf(items, size * 2);
            items[size++] = x;
        }
        T pop() {
            if (size == 0) throw new RuntimeException("empty");
            T x = items[--size];
            items[size] = null;
            return x;
        }
        boolean isEmpty() { return size == 0; }
    }
    public static void main(String[] args) {
        Stack<String> s = new Stack<>();
        for (String w : "to be or not to be".split(" ")) s.push(w);
        while (!s.isEmpty()) System.out.print(s.pop() + " ");
        System.out.println();
        try {
            s.pop();
        } catch (RuntimeException e) {
            System.out.println("caught " + e.getMessage());
        }
    }
}
