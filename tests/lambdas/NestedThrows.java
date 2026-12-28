import java.io.*;

/** Calls inside lambdas of calls, where each finds out what it throws. */
class NestedThrows {
    interface Body<R, X extends Exception> {
        R run() throws X;
    }

    static <R, X extends Exception> R go(Body<R, X> b) throws X {
        return b.run();
    }

    static int read(int i) throws IOException {
        if (i > 1) throw new IOException("no " + i);
        return i;
    }

    public static void main(String[] args) throws IOException {
        int k = go(() -> go(() -> read(1)));
        System.out.println(k);
        System.out.println(go(() -> go(() -> go(() -> "calm"))));
        try {
            int m = go(() -> { return go(() -> read(2)); });
            System.out.println(m);
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
        go(() -> go(() -> read(3)));
    }
}
