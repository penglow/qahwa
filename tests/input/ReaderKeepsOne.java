import java.io.*;
import java.nio.charset.StandardCharsets;

// A reader that has to give one character takes two and keeps the second, even when it is closed in between.
class ReaderKeepsOne {
    static InputStreamReader reader(String s, int most) {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        return new InputStreamReader(new InputStream() {
            int p;
            public int read() { return p < b.length ? b[p++] & 255 : -1; }
            public int read(byte[] c, int off, int len) {
                if (p >= b.length) return -1;
                int k = Math.min(Math.min(most, len), b.length - p);
                System.arraycopy(b, p, c, off, k);
                p += k;
                return k;
            }
            public int available() { return b.length - p; }
        }, StandardCharsets.UTF_8);
    }
    static void show(Reader r, int len) {
        char[] c = new char[4];
        try {
            int n = len == 0 ? r.read() : r.read(c, 0, len);
            System.out.print(n + ":" + (int) c[0] + "," + (int) c[1] + "," + (int) c[2] + " ");
        } catch (IOException e) {
            System.out.print(e.getMessage() + " ");
        }
    }
    public static void main(String[] args) throws IOException {
        for (String s : new String[] {"abcde", "a\uD83D\uDE00bc", "\uD83D\uDE00\uD83D\uDE00x", "a"})
            for (int most = 1; most < 9; most += 3) {
                for (int first = 0; first < 4; first++) {
                    Reader r = reader(s, most);
                    show(r, first);
                    show(r, 2);
                    show(r, 0);
                    r.close();
                    show(r, 1);
                    show(r, 0);
                    show(r, 0);
                    System.out.println();
                }
            }
        // The line feed after a carriage return is still left out when the read in between fails.
        BufferedReader b = new BufferedReader(new Reader() {
            int n;
            public int read(char[] c, int off, int len) throws IOException {
                n++;
                if (n == 2) throw new IOException("bad");
                if (n > 3) return -1;
                String s = n == 1 ? "x\r" : "\ny";
                s.getChars(0, 2, c, off);
                return 2;
            }
            public void close() { }
        });
        System.out.println(b.readLine());
        show(b, 3);
        show(b, 3);
        System.out.println();
    }
}
