package qahwa;

// Prints the stacks of an exception and of those that belong to it.
class Traces {
    final java.io.PrintStream out;
    // Those that were printed.
    Throwable[] seen = new Throwable[4];
    int count;

    Traces(java.io.PrintStream out) {
        this.out = out;
    }

    // Room in memory for the lines from the host.
    static int at, room;

    // `inside` are lines of the JDK's own code.
    static String lines(String inside, Trace trace, Throwable of) {
        String s = "";
        for (int from = 0, to; from < inside.length; from = to + 1) {
            to = inside.indexOf('\n', from);
            if (to < 0) to = inside.length;
            s = s + "\tat java.base/" + inside.substring(from, to) + "\n";
        }
        int size = Mem.frames(trace, Mem.number(of), at, room);
        if (size > room) {
            room = size + 65535 & -65536;
            at = Mem.more(room);
            Mem.frames(trace, Mem.number(of), at, room);
        }
        byte[] bytes = new byte[size];
        for (int i = 0; i < size; i++) bytes[i] = (byte) Mem.load8(at + i);
        Chars c = Mem.chars(size);
        return s + new String(c, Utf8.decode(bytes, 0, size, c));
    }

    static StackTraceElement[] elements(String s) {
        int n = 0;
        for (int i = 0; i < s.length; i++) if (s.charAt(i) == '\n') n++;
        StackTraceElement[] all = new StackTraceElement[n];
        for (int i = 0, from = 0, to; i < n; i++, from = to + 1) {
            to = s.indexOf('\n', from);
            all[i] = new StackTraceElement(s.substring(from + 4, to));
        }
        return all;
    }

    // `around` are the lines of the exception that this one is printed for.
    void print(Throwable t, String around, String tab, String caption) {
        for (int i = 0; i < count; i++) {
            if (seen[i] == t) {
                out.println(tab + caption + "[CIRCULAR REFERENCE: " + t + "]");
                return;
            }
        }
        if (count == seen.length) {
            Throwable[] more = new Throwable[count * 2];
            for (int i = 0; i < count; i++) more[i] = seen[i];
            seen = more;
        }
        seen[count++] = t;
        out.println(tab + caption + t);
        String own = t.lines();
        // Lines that both stacks end with are only counted.
        int i = own.length, j = around.length, end = i, common = 0;
        while (i > 0 && j > 0 && own.charAt(i - 1) == around.charAt(j - 1)) {
            i--;
            j--;
            if ((i == 0 || own.charAt(i - 1) == '\n') && (j == 0 || around.charAt(j - 1) == '\n')) {
                common++;
                end = i;
            }
        }
        for (int from = 0, to; from < end; from = to) {
            to = own.indexOf('\n', from) + 1;
            out.print(tab + own.substring(from, to));
        }
        if (common > 0) out.println(tab + "\t... " + common + " more");
        for (Throwable s : t.getSuppressed()) print(s, own, tab + "\t", "Suppressed: ");
        Throwable cause = t.getCause();
        if (cause != null) print(cause, own, tab, "Caused by: ");
    }
}
