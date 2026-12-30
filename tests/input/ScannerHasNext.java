import java.io.*;
import java.util.*;
class ScannerHasNext {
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
    public static void main(String[] args) {
        Scanner sc = new Scanner(new Chunk("a,,")).useDelimiter(",");
        System.out.println(sc.next());
        System.out.println(sc.hasNext());
    }
}
