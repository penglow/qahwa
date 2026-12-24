package qahwa.oracle;

import java.io.PrintStream;
import java.io.PrintWriter;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** What a program's calls to System.exit and to the stack trace methods are redirected to. */
public final class Hooks {
    private Hooks() {}

    public static void exit(int status) {
        Oracle.ProgramThread thread = (Oracle.ProgramThread) Thread.currentThread();
        thread.finish("ran", status & 0xff);
        throw new Oracle.Exit();
    }

    public static void printStackTrace(Throwable thrown) {
        trim(thrown);
        thrown.printStackTrace();
    }

    public static void printStackTrace(Throwable thrown, PrintStream stream) {
        trim(thrown);
        thrown.printStackTrace(stream);
    }

    public static void printStackTrace(Throwable thrown, PrintWriter writer) {
        trim(thrown);
        thrown.printStackTrace(writer);
    }

    public static StackTraceElement[] getStackTrace(Throwable thrown) {
        trim(thrown);
        return thrown.getStackTrace();
    }

    /** Remove the harness's own frames, which come after the program's last one. "... 3 more" then comes out right too. */
    static void trim(Throwable thrown) {
        trim(thrown, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static void trim(Throwable thrown, Set<Throwable> seen) {
        if (thrown == null || !seen.add(thrown)) return;
        StackTraceElement[] trace = thrown.getStackTrace();
        int length = trace.length;
        while (length > 0 && harness(trace[length - 1])) length--;
        if (length < trace.length) {
            thrown.setStackTrace(java.util.Arrays.copyOf(trace, length));
        }
        trim(thrown.getCause(), seen);
        for (Throwable suppressed : thrown.getSuppressed()) trim(suppressed, seen);
    }

    private static boolean harness(StackTraceElement frame) {
        String name = frame.getClassName();
        return name.startsWith("qahwa.oracle.") || name.startsWith("jdk.internal.reflect.") || name.startsWith("java.lang.reflect.")
                || name.equals("java.lang.Class") && frame.getMethodName().startsWith("forName");
    }
}
