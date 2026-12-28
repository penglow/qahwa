import java.io.*;
import java.util.function.*;

/** Nested calls that find out what they throw, inside `try`, and inner classes below a raw class. */
class ThrowsInTry {
    interface Body<R, X extends Exception> {
        R run() throws X;
    }

    static class Outer<T> {
        class Inner {
            public String toString() { return "inner"; }
        }
    }

    static class Raw extends Outer {
        Supplier<Object> make = Inner::new;
    }

    static <R, X extends Exception> R go(Body<R, X> b) throws X {
        return b.run();
    }

    static int read(int i) throws IOException {
        if (i == 1) throw new FileNotFoundException("gone");
        if (i == 2) throw new IOException("broken");
        return i;
    }

    static int part(int i) throws Exception {
        return go(() -> { try { return go(() -> read(i)); } catch (FileNotFoundException e) { return -1; } });
    }

    static int both(int i) throws IOException {
        return go(() -> { if (i == 3) throw new IOException("three"); return go(() -> i); });
    }

    public static void main(String[] args) throws Exception {
        int k = go(() -> { try { return go(() -> read(2)); } catch (Exception e) { return -2; } });
        System.out.println(k + " " + part(0) + " " + part(1) + " " + both(4) + " " + new Raw().make.get());
        try {
            part(2);
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
        both(3);
    }
}
