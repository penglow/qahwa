import java.io.*;
import java.util.*;
class ScannerChunkDelimiters {
    static class Chunk extends Reader {
        final String s; int i;
        Chunk(String s) { this.s = s; }
        public int read(char[] b, int off, int len) {
            if (i >= s.length()) return -1;
            b[off] = s.charAt(i++);
            return 1;
        }
        public void close() {}
    }
    static void run(String text) {
        Scanner sc = new Scanner(new Chunk(text)).useDelimiter(",");
        StringBuilder out = new StringBuilder();
        while (sc.hasNext()) out.append('<').append(sc.next()).append('>');
        System.out.println(text + " " + out);
    }
    public static void main(String[] args) {
        run("a,,");
        run("a,,b");
        run("a,");
        Scanner full = new Scanner("a,,").useDelimiter(",");
        StringBuilder out = new StringBuilder();
        while (full.hasNext()) out.append('<').append(full.next()).append('>');
        System.out.println("full " + out);
    }
}
