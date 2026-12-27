/** JLS 11.1.1, 11.1.2, 11.3: own checked and unchecked exceptions, constructors and overridden methods. */
class OwnExceptions {
    static class Checked extends Exception {
        final int code;
        Checked(int code, String msg) { super(msg); this.code = code; }
        Checked(int code, String msg, Throwable cause) { super(msg, cause); this.code = code; }
    }
    static class NoMessage extends Exception { NoMessage() { super(); } }
    static class MessageOnly extends Exception { MessageOnly(String m) { super(m); } }
    static class MessageAndCause extends Exception { MessageAndCause(String m, Throwable c) { super(m, c); } }
    static class CauseOnly extends Exception { CauseOnly(Throwable c) { super(c); } }
    static class Unchecked extends RuntimeException {
        final String tag;
        Unchecked() { super(); tag = "none"; }
        Unchecked(String m) { super(m); tag = "msg"; }
        Unchecked(String m, Throwable c) { super(m, c); tag = "both"; }
        Unchecked(Throwable c) { super(c); tag = "cause"; }
    }
    static class OwnMessage extends RuntimeException {
        OwnMessage(String m) { super(m); }
        public String getMessage() { return "own-msg[" + super.getMessage() + "]"; }
    }
    static class OwnLocalized extends Exception {
        OwnLocalized(String m) { super(m); }
        public String getMessage() { return "gm:" + super.getMessage(); }
        public String getLocalizedMessage() { return "glm:" + super.getMessage(); }
    }
    static class OwnToString extends RuntimeException {
        final int n;
        OwnToString(int n, String m) { super(m); this.n = n; }
        public String toString() { return "OwnToString#" + n + "(" + getMessage() + ")"; }
    }
    static class OwnToStringChecked extends Exception {
        OwnToStringChecked(String m, Throwable c) { super(m, c); }
        public String toString() { return "checked!" + super.toString(); }
    }

    static void show(String name, Throwable t) {
        System.out.println(name + " class=" + t.getClass().getName());
        System.out.println("  msg=" + t.getMessage());
        System.out.println("  str=" + t);
        System.out.println("  loc=" + t.getLocalizedMessage());
        System.out.println("  cause=" + (t.getCause() == null ? "null" : t.getCause().toString()));
    }

    static void throwDeclared() throws Checked {
        throw new Checked(4, "declared", new IllegalArgumentException("why"));
    }

    public static void main(String[] args) {
        try {
            throw new Checked(1, "bad");
        } catch (Checked e) {
            show("checked1", e);
            System.out.println("  code=" + e.code);
        }
        try {
            throwDeclared();
        } catch (Checked e) {
            show("checked2", e);
            System.out.println("  code=" + e.code);
        }
        show("nomessage", new NoMessage());
        show("messageonly", new MessageOnly("hello"));
        show("messageandcause", new MessageAndCause("with cause", new IllegalStateException("inner")));
        show("causeonly", new CauseOnly(new IllegalStateException("root")));
        show("causeonly-null", new CauseOnly(null));
        show("unchecked0", new Unchecked());
        show("unchecked1", new Unchecked("u1"));
        show("unchecked2", new Unchecked("u2", new IllegalArgumentException("c2")));
        show("unchecked3", new Unchecked(new IllegalArgumentException("c3")));
        show("ownmessage", new OwnMessage("abc"));
        try {
            throw new OwnLocalized("loc");
        } catch (OwnLocalized e) {
            show("ownlocalized", e);
        }
        try {
            throw new OwnToString(5, "five");
        } catch (RuntimeException e) {
            show("owntostring", e);
        }
        try {
            throw new OwnToStringChecked("chk", new IllegalStateException("under"));
        } catch (OwnToStringChecked e) {
            show("owntostringchecked", e);
        }
        // own exception thrown from a method, caught by a superclass catch
        try {
            throwDeclared();
        } catch (Exception e) {
            System.out.println("asException " + e.getClass().getName() + " " + e.getMessage());
        }
        // own unchecked exception with fields and overridden getMessage
        try {
            throw new Unchecked("field test", new RuntimeException("cause test"));
        } catch (RuntimeException e) {
            Unchecked u = (Unchecked) e;
            System.out.println("tag=" + u.tag + " msg=" + u.getMessage() + " causeMsg=" + u.getCause().getMessage());
        }
    }
}
