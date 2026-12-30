import java.io.*;
class InputStreamReads {
    static class In extends InputStream {
        int calls;
        public int read() { calls++; return -1; }
        public int read(byte[] b, int off, int len) { calls++; return len > 2 ? 2 : -1; }
    }
    public static void main(String[] args) throws Exception {
        In in = new In();
        byte[] b = in.readNBytes(4);
        System.out.println(b.length + " " + in.calls);
        In in2 = new In();
        System.out.println(in2.readAllBytes().length + " " + in2.calls);
    }
}
