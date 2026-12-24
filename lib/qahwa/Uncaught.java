package qahwa;

// What Java prints when an exception reaches the end of the program.
class Uncaught {
    static void print(String s) {
        Out.on(2);
        Out.print(s);
        Out.flush();
    }

    static void inside() {
        String s = Fail.inside;
        for (int from = 0, to; from < s.length; from = to + 1) {
            to = s.indexOf('\n', from);
            if (to < 0) to = s.length;
            print("\tat java.base/");
            print(s.substring(from, to));
            print("\n");
        }
    }

    // In a static initializer, there are two stacks: of the exception, and of the error it became. An error stays as it is.
    static void report(boolean first) {
        String m = Fail.message;
        String what = m == null ? Fail.name : Text.join(Text.join(Fail.name, ": "), m);
        int n = Mem.frames(0, 0, 0);
        if (!first || Fail.name.endsWith("Error")) {
            print("Exception in thread \"main\" ");
            print(what);
            print("\n");
            inside();
            int at = Mem.more(n);
            Mem.frames(0, at, n);
            Mem.write(2, at, n);
            return;
        }
        print("Exception in thread \"main\" java.lang.ExceptionInInitializerError\n");
        int m2 = Mem.frames(1, 0, 0);
        int cause = Mem.more(n + m2);
        int outer = cause + n;
        Mem.frames(0, cause, n);
        Mem.frames(1, outer, m2);
        Mem.write(2, outer, m2);
        print("Caused by: ");
        print(what);
        print("\n");
        inside();
        // Lines that both stacks end with are only counted.
        int common = 0, end = n;
        for (int i = n, j = m2; i > 0 && j > 0 && Mem.load8(cause + i - 1) == Mem.load8(outer + j - 1); ) {
            i--;
            j--;
            if ((i == 0 || Mem.load8(cause + i - 1) == '\n') && (j == 0 || Mem.load8(outer + j - 1) == '\n')) {
                common++;
                end = i;
            }
        }
        Mem.write(2, cause, end);
        if (common > 0) {
            print("\t... ");
            Mem.write(2, Numbers.TEXT, Numbers.text(common));
            print(" more\n");
        }
    }
}
