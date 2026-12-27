/** Everything that a StackTraceElement prints, and stacks that a program sets or replaces itself. */
import java.util.*;
class ElementFormats {
    static void p(StackTraceElement e) {
        System.out.println(e + " | " + e.getClassLoaderName() + " " + e.getModuleName() + " " + e.getModuleVersion() + " " + e.getClassName() + " " + e.getMethodName() + " " + e.getFileName() + " " + e.getLineNumber() + " " + e.isNativeMethod() + " " + e.hashCode());
    }
    interface Run { void run(); }
    static void t(Run r) { try { r.run(); System.out.println("ok"); } catch (Throwable t) { t.printStackTrace(System.out); } }
    public static void main(String[] args) {
        try { new ArrayList<Integer>().get(0); } catch (Exception e) { for (StackTraceElement x : e.getStackTrace()) System.out.println(x + " " + x.getModuleName()); }
        String[] l = { null, "", "app", "x" }, m = { null, "", "java.base", "mod" }, v = { null, "", "25", "9" };
        for (String a : l) for (String b : m) for (String c : v) p(new StackTraceElement(a, b, c, "A.B", "m", "ElementFormats.java", 5));
        p(new StackTraceElement("A.B", "m", "ElementFormats.java", 0));
        p(new StackTraceElement("A.B", "m", "ElementFormats.java", -1));
        p(new StackTraceElement("A.B", "m", "ElementFormats.java", -2));
        p(new StackTraceElement("A.B", "m", "ElementFormats.java", -3));
        p(new StackTraceElement("A.B", "m", null, 4));
        p(new StackTraceElement("A.B", "m", null, -2));
        p(new StackTraceElement("", "", "", 4));
        System.out.println("A.B".hashCode() + " " + "m".hashCode() + " " + "ElementFormats.java".hashCode());
        t(new Run() { public void run() { new StackTraceElement(null, "m", "F", 1); } });
        t(new Run() { public void run() { new StackTraceElement("A", null, "F", 1); } });
        t(new Run() { public void run() { new Throwable().setStackTrace(null); } });
        t(new Run() { public void run() { new Throwable().setStackTrace(new StackTraceElement[] { new StackTraceElement("A", "b", "c", 1), null }); } });
        var x = new StackTraceElement("A.B", "m", "ElementFormats.java", 5);
        System.out.println(x.equals(new StackTraceElement("A.B", "m", "ElementFormats.java", 5)) + " " + x.equals(new StackTraceElement("app", null, null, "A.B", "m", "ElementFormats.java", 5)) + " " + x.equals(null) + " " + x.equals("x"));
        System.out.println(x.equals(new StackTraceElement("A.B", "m", "ElementFormats.java", 6)) + " " + x.equals(new StackTraceElement("A.B", "m", null, 5)));
        class Q extends Exception { Q() { super("q", null, true, false); } }
        var q = new Q(); System.out.println(q.getStackTrace().length + ""); q.setStackTrace(new StackTraceElement[] { x }); q.printStackTrace(System.out); System.out.println(q.getStackTrace().length);
        class T extends Exception { public Throwable fillInStackTrace() { return this; } }
        var y = new T(); System.out.println(y.getStackTrace().length); y.printStackTrace(System.out);
        y.setStackTrace(new StackTraceElement[] { x }); y.printStackTrace(System.out);
        var z = new Exception("z"); z.setStackTrace(new StackTraceElement[] { x }); z.fillInStackTrace(); z.printStackTrace(System.out);
        var w = new Exception("w", z); w.setStackTrace(z.getStackTrace()); w.printStackTrace(System.out);
        w.setStackTrace(new StackTraceElement[] { x, z.getStackTrace()[0] }); w.printStackTrace(System.out);
        StackTraceElement[] big = new StackTraceElement[3]; Arrays.fill(big, x); w.setStackTrace(big); z.setStackTrace(big); w.printStackTrace(System.out);
    }
}
