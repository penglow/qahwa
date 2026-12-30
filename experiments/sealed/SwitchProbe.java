// Black-box probe of switch matching order: null, MatchException, accessors and guards.
// Run with: java experiments/sealed/SwitchProbe.java
import java.util.ArrayList;
import java.util.List;

public class SwitchProbe {
    static final List<String> log = new ArrayList<>();
    static void mark(String s) { log.add(s); }
    static String taken() { String s = String.join(",", log); log.clear(); return "[" + s + "]"; }

    sealed interface I permits A, B, C {}
    record A(String label) implements I {}
    record B(int value) implements I {}
    static final class C implements I {}
    record P(Object first, Object second) {
        public Object first() { mark("P.first"); return first; }
        public Object second() { mark("P.second"); return second; }
    }
    record N(Object inner) {
        public Object inner() { mark("N.inner"); return inner; }
    }
    record Bad(Object value) {
        public Object value() { mark("Bad.value"); throw new IllegalStateException("boom"); }
    }
    static int flips;
    record Flip(Object value) {
        public Object value() { mark("Flip.value" + flips); return (flips++ % 2 == 0) ? new A("x") : new C(); }
    }
    enum Color { RED, BLUE }

    static String nullObject(Object o) {
        return switch (o) { case String s -> "s"; default -> "d"; };
    }
    static String nullString(String s) {
        return switch (s) { case "a" -> "a"; default -> "d"; };
    }
    static String nullInteger(Integer i) {
        return switch (i) { case 1 -> "one"; default -> "d"; };
    }
    static String nullCharacter(Character c) {
        return switch (c) { case 'a' -> "a"; default -> "d"; };
    }
    static String nullEnum(Color c) {
        return switch (c) { case RED -> "r"; default -> "d"; };
    }
    static String nullHandled(Object o) {
        return switch (o) { case null -> "null"; default -> "d"; };
    }
    static String nullDefault(Object o) {
        return switch (o) { case null, default -> "either"; };
    }

    static String twoCases(Object o) {
        String r = switch (o) {
            case P(A a, B b) -> "AB";
            case P(A a, C c) -> "AC";
            default -> "other";
        };
        return r + " " + taken();
    }
    static String wildcardCase(Object o) {
        String r = switch (o) {
            case P(A a, B b) -> "AB";
            case P(_, C c) -> "xC";
            default -> "other";
        };
        return r + " " + taken();
    }
    static String nestedShortCircuit(Object o) {
        String r = switch (o) {
            case P(N(A a), B b) -> "NAB";
            default -> "other";
        };
        return r + " " + taken();
    }
    static String nestedFull(Object o) {
        String r = switch (o) {
            case P(N(A a), B b) -> "NAB";
            default -> "other";
        };
        return r + " " + taken();
    }
    static String alternatingMerged() {
        flips = 1;
        String r = switch (new Flip(null)) {
            case Flip(A a) -> "A";
            case Flip(C c) -> "C";
            default -> "other";
        };
        return r + " " + taken();
    }
    static String alternatingWildcard() {
        flips = 1;
        String r = switch (new Flip(null)) {
            case Flip(A a) -> "A";
            case Flip(_) -> "any";
            default -> "other";
        };
        return r + " " + taken();
    }

    interface Y {}
    sealed interface G<T> permits GA, GB {}
    record GA<T>(T value) implements G<T> {}
    record GB<T extends Y>(T value) implements G<T> {}
    record Z() implements Y {}
    static <T> int generic(G<T> g) {
        return switch (g) { case GA<T> x -> 1; };
    }
    static String accessorFailure(Object o) {
        try {
            return switch (o) { case Bad(Object x) -> "ok"; default -> "d"; };
        } catch (MatchException e) {
            return e.getClass().getName() + " | " + e.getMessage() + " | cause " + e.getCause();
        }
    }
    static String guardFailure(Object o) {
        try {
            return switch (o) {
                case String s when badGuard() -> "s";
                default -> "d";
            };
        } catch (Throwable t) {
            return t.getClass().getName() + " | " + t.getMessage();
        }
    }
    static boolean badGuard() { throw new IllegalArgumentException("guard"); }
    static String guardNull(Object o) {
        try {
            return switch (o) { case String s when noBoolean() -> "s"; default -> "d"; };
        } catch (Throwable t) {
            return t.getClass().getName() + " | " + t.getMessage();
        }
    }
    static Boolean noBoolean() { return null; }

    static void show(String name, Runnable r) {
        try { r.run(); System.out.println(name + ": ok"); }
        catch (Throwable t) {
            StringBuilder sb = new StringBuilder(name + ": " + t);
            int n = 0;
            for (StackTraceElement e : t.getStackTrace()) {
                if (e.getClassName().startsWith("SwitchProbe") || e.getClassName().equals("java.util.Objects")) {
                    sb.append(" | ").append(e.getMethodName()).append(":").append(e.getLineNumber());
                    if (++n == 4) break;
                }
            }
            Throwable c = t.getCause();
            if (c != null) {
                sb.append(" | cause ").append(c).append(" | ");
                for (StackTraceElement e : c.getStackTrace()) {
                    if (e.getClassName().startsWith("SwitchProbe")) {
                        sb.append(e.getMethodName()).append(":").append(e.getLineNumber());
                        break;
                    }
                }
            }
            System.out.println(sb);
        }
    }

    public static void main(String[] args) {
        System.out.println("nullHandled: " + nullHandled(null));
        System.out.println("nullDefault: " + nullDefault(null));
        show("nullObject", () -> nullObject(null));
        show("nullString", () -> nullString(null));
        show("nullInteger", () -> nullInteger(null));
        show("nullCharacter", () -> nullCharacter(null));
        show("nullEnum", () -> nullEnum(null));
        Object pac = new P(new A("a"), new C());
        Object pab = new P(new A("a"), new B(1));
        System.out.println("twoCases AC: " + twoCases(pac));
        System.out.println("twoCases AB: " + twoCases(pab));
        System.out.println("wildcardCase AC: " + wildcardCase(pac));
        System.out.println("nestedShortCircuit: " + nestedShortCircuit(new P(new N(new A("a")), new C())));
        System.out.println("nestedFull: " + nestedFull(new P(new N(new A("a")), new B(1))));
        System.out.println("alternatingMerged: " + alternatingMerged());
        System.out.println("alternatingWildcard: " + alternatingWildcard());
        System.out.println("accessorFailure: " + accessorFailure(new Bad(null)));
        System.out.println("guardFailure: " + guardFailure("s"));
        System.out.println("guardNull: " + guardNull("s"));
        show("genericMatch", () -> generic(new GB<Y>(new Z())));
        show("bodyThrow", () -> { throw new IllegalStateException("body"); });
    }
}
