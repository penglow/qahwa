import java.io.*;
class InputStreamBuffer {
    static class In extends InputStream {
        final int chunk; int calls;
        In(int chunk) { this.chunk = chunk; }
        public int read() { calls++; return -1; }
        public int read(byte[] b, int off, int len) {
            calls++;
            if (len > chunk) return chunk;
            return -1;
        }
    }
    public static void main(String[] args) throws Exception {
        In one = new In(1);
        System.out.println(one.readNBytes(20000).length + " " + one.calls);
        In two = new In(2);
        System.out.println(two.readAllBytes().length + " " + two.calls);
        In four = new In(2);
        System.out.println(four.readNBytes(4).length + " " + four.calls);
        In full = new In(1 << 20);
        System.out.println(full.readNBytes(16384).length + " " + full.calls);
        In grow = new In(1 << 20);
        System.out.println(grow.readNBytes(16385).length + " " + grow.calls);
    }
}
