// Caught failures in constructors, generated methods and record pattern accessors (JLS 8.10.3, 14.30.2).
class RecordExceptionsCaught {
    static class Boom {
        final String name;
        Boom(String name) { this.name = name; }
        public boolean equals(Object o) { throw new IllegalStateException("eq " + name); }
        public int hashCode() { throw new IllegalStateException("hc " + name); }
        public String toString() { throw new IllegalStateException("ts " + name); }
    }
    record FailedEquals(Boom b) { }
    record FailedHash(Boom b) { }
    record FailedText(Boom b) { }

    record CompactFail(int x) {
        CompactFail { if (x < 0) throw new IllegalArgumentException("compact " + x); }
    }

    record CanonFail(int x) {
        CanonFail(int x) {
            if (x < 0) throw new IllegalArgumentException("canon " + x);
            this.x = x;
        }
    }

    record DelegatingFail(int x, int y) {
        DelegatingFail(int x) { this(x, 1); }
        DelegatingFail(int x, int y) {
            if (x < 0) throw new IllegalArgumentException("delegate " + x);
            this.x = x + y;
            this.y = y;
        }
    }

    record PatternAccessor(Object a, Object b) {
        static StringBuilder calls = new StringBuilder();
        public Object a() {
            calls.append("a ");
            if ("boom".equals(a)) throw new IllegalStateException("accessor a");
            return a;
        }
        public Object b() {
            calls.append("b ");
            if ("boom".equals(b)) throw new IllegalStateException("accessor b");
            return b;
        }
    }

    static void trace(String label, Throwable t) {
        System.out.println(label + ": " + t);
        for (StackTraceElement e : t.getStackTrace()) {
            if (!e.getClassName().startsWith("java.")) System.out.println("  " + e);
        }
        if (t.getCause() != null) trace("cause", t.getCause());
    }

    public static void main(String[] args) {
        try {
            new FailedEquals(new Boom("a")).equals(new FailedEquals(new Boom("b")));
        } catch (RuntimeException e) { trace("equals", e); }
        try { new FailedHash(new Boom("h")).hashCode(); } catch (RuntimeException e) { trace("hash", e); }
        try { System.out.println(new FailedText(new Boom("t"))); } catch (RuntimeException e) { trace("text", e); }
        FailedEquals self = new FailedEquals(new Boom("self"));
        System.out.println("self equals skips components: " + self.equals(self));
        try { new CompactFail(-1); } catch (IllegalArgumentException e) { System.out.println("compact " + e.getMessage()); }
        try { new CanonFail(-2); } catch (IllegalArgumentException e) { System.out.println("canon " + e.getMessage()); }
        try { new DelegatingFail(-3); } catch (IllegalArgumentException e) { trace("delegate", e); }
        Object good = new PatternAccessor("x", "y");
        PatternAccessor.calls.setLength(0);
        if (good instanceof PatternAccessor(String a, String b)) {
            System.out.println("good " + a + b + " calls=" + PatternAccessor.calls);
        }
        Object firstBoom = new PatternAccessor("boom", "y");
        PatternAccessor.calls.setLength(0);
        try {
            if (firstBoom instanceof PatternAccessor(String a, String b)) System.out.println("no");
        } catch (MatchException e) {
            System.out.println("pattern first: " + e.getMessage() + " calls=" + PatternAccessor.calls);
            System.out.println("match cause: " + e.getCause() + " type=" + e.getCause().getClass().getSimpleName());
        }
        Object secondBoom = new PatternAccessor("x", "boom");
        PatternAccessor.calls.setLength(0);
        try {
            if (secondBoom instanceof PatternAccessor(_, _)) System.out.println("no");
        } catch (MatchException e) { System.out.println("pattern second calls=" + PatternAccessor.calls); }
        PatternAccessor.calls.setLength(0);
        System.out.println(new PatternAccessor("x", "y") instanceof PatternAccessor(String a, Integer b));
        System.out.println("short circuit calls=" + PatternAccessor.calls);
        PatternAccessor.calls.setLength(0);
        System.out.println(new PatternAccessor(Integer.valueOf(5), "boom") instanceof PatternAccessor(String a, String b) ? "yes" : "no");
        System.out.println("unreached calls=" + PatternAccessor.calls);
    }
}
