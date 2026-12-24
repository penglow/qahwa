class Uncaught {
    static void print(String constant) {
        int at = Mem.address(constant);
        Mem.write(2, at + 4, Mem.load32(at));
    }

    static void instantiation() {
        PrintStream.flush();
        print("Exception in thread \"main\" java.lang.InstantiationException\n");
    }

    static void arithmetic() {
        PrintStream.flush();
        print("Exception in thread \"main\" java.lang.ArithmeticException: / by zero\n");
        int n = Mem.frames(0, 0, 0);
        int at = Mem.more(n);
        Mem.frames(0, at, n);
        Mem.write(2, at, n);
    }

    /** The same inside a static initializer. Lines that both stacks end with are only counted. */
    static void initializer() {
        PrintStream.flush();
        print("Exception in thread \"main\" java.lang.ExceptionInInitializerError\n");
        int n = Mem.frames(0, 0, 0), m = Mem.frames(1, 0, 0);
        int cause = Mem.more(n + m);
        int outer = cause + n;
        Mem.frames(0, cause, n);
        Mem.frames(1, outer, m);
        Mem.write(2, outer, m);
        print("Caused by: java.lang.ArithmeticException: / by zero\n");
        int common = 0, end = n;
        for (int i = n, j = m; i > 0 && j > 0 && Mem.load8(cause + i - 1) == Mem.load8(outer + j - 1); ) {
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
