import java.io.*;
import java.nio.charset.StandardCharsets;

// Streams that give nothing for a while, fail when asked what is ready, or start before their array.
class OddSources {
    static class Slow extends Reader {
        final String text;
        final int every;
        int at, calls;
        Slow(String text, int every) { this.text = text; this.every = every; }
        public int read(char[] c, int off, int len) {
            if (++calls % every != 0) return 0;
            if (at >= text.length()) return -1;
            c[off] = text.charAt(at++);
            return 1;
        }
        public void close() { }
    }
    static class Unsure extends InputStream {
        final byte[] bytes;
        final int empty;
        int at, calls;
        Unsure(String text, int empty) { bytes = text.getBytes(StandardCharsets.UTF_8); this.empty = empty; }
        public int read() { return at < bytes.length ? bytes[at++] & 255 : -1; }
        public int read(byte[] b, int off, int len) {
            if (++calls == empty) return 0;
            if (at >= bytes.length) return -1;
            b[off] = bytes[at++];
            return 1;
        }
        public int available() throws IOException { throw new IOException("unsure"); }
    }
    interface Step { Object get() throws Exception; }
    static void show(String name, Step s) {
        try {
            System.out.println(name + " " + s.get());
        } catch (Exception e) {
            System.out.println(name + " " + e);
        }
    }
    public static void main(String[] args) {
        for (String text : new String[] {"a\r\n", "a\r\n\r\nb", "\r\n", "a\r", ""})
            for (int every = 1; every < 4; every++)
                for (int size = 1; size < 4; size++) {
                    BufferedReader r = new BufferedReader(new Slow(text, every), size);
                    show("lines", () -> r.readLine() + "|" + r.readLine() + "|" + r.readLine());
                    BufferedReader q = new BufferedReader(new Slow(text, every), size);
                    show("mixed", () -> q.readLine() + "|" + q.read() + "|" + q.read() + "|" + q.skip(1));
                }
        for (int empty = 0; empty < 4; empty++) {
            InputStreamReader r = new InputStreamReader(new Unsure("a\u20acbc", empty), StandardCharsets.UTF_8);
            for (int i = 0; i < 4; i++) {
                show("ready", r::ready);
                show("read", r::read);
                char[] c = new char[3];
                show("array", () -> r.read(c) + ":" + (int) c[0] + "," + (int) c[1]);
            }
        }
        show("before", () -> new ByteArrayInputStream(new byte[] {1, 2, 3}, -1, 2).available());
        show("before", () -> new ByteArrayInputStream(new byte[] {1, 2, 3}, -1, 2).read());
        show("null", () -> new StringReader("a").read((java.nio.CharBuffer) null));
        show("null", () -> new Slow("a", 1).read((java.nio.CharBuffer) null));
    }
}
