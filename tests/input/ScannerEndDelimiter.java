import java.io.*;
import java.util.*;

// `$` as a delimiter: the end of what was read so far is not the end of the text.
class ScannerEndDelimiter {
    static Reader slow(String s) {
        return new Reader() {
            int p;
            public int read(char[] c, int off, int len) {
                if (p >= s.length()) return -1;
                c[off] = s.charAt(p++);
                return 1;
            }
            public void close() { }
        };
    }
    public static void main(String[] args) {
        for (String text : new String[] {"a\nb\nc", "a\nb\n", "a\r\nb\r\n", "\n", "\r\n\r\n", "", "1\n\n2\u2028"})
            for (String by : new String[] {"$", "\\n|$", "x$", "\\r?$", ",*$"}) {
                Scanner s = new Scanner(slow(text)).useDelimiter(by);
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 6 && s.hasNext(); i++) b.append('[').append(s.next()).append(']');
                System.out.println(b.toString().replace("\n", "<LF>").replace("\r", "<CR>"));
            }
    }
}
