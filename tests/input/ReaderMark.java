import java.io.*;
import java.util.Random;

/** mark and reset of BufferedReader, with small buffers and random calls. */
public class ReaderMark {
    static String shown(String s) {
        return s == null ? "null" : s.replace("\n", "~").replace("\r", "^");
    }

    static String step(BufferedReader r, int op, int k) throws IOException {
        switch (op) {
            case 0: r.mark(k); return "mark" + k;
            case 1: r.reset(); return "reset";
            case 2: return "line " + shown(r.readLine());
            case 3: return "skip " + r.skip(k);
            case 4: {
                char[] c = new char[k];
                int n = r.read(c, 0, k);
                return "read " + n + shown(new String(c, 0, Math.max(n, 0)));
            }
            default: {
                int c = r.read();
                return "one " + (c < 0 ? "-1" : shown("" + (char) c));
            }
        }
    }

    public static void main(String[] args) throws IOException {
        Random random = new Random(3);
        String text = "ab\ncd\r\nefgh\r\r\nijklmnop\n\n\rqrstuvwxyz0123456789\r\nend";
        for (int i = 0; i < 1500; i++) {
            BufferedReader r = new BufferedReader(new StringReader(text), 1 + random.nextInt(12));
            StringBuilder line = new StringBuilder();
            for (int j = 0; j < 12; j++) {
                try {
                    line.append(step(r, random.nextInt(6), random.nextInt(random.nextBoolean() ? 4 : 20)));
                } catch (IOException e) {
                    line.append(e.getMessage());
                }
                line.append("; ");
            }
            System.out.println(line);
        }
        BufferedReader r = new BufferedReader(new StringReader("abc"));
        System.out.println(r.markSupported() + " " + new InputStreamReader(System.in).markSupported());
        try {
            r.mark(-1);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        r.close();
        try {
            r.mark(1);
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
        try {
            r.reset();
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
    }
}
