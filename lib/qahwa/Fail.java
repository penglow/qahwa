package qahwa;

// Failures of a running program. Nothing here returns.
class Fail {
    // `inside` are the lines of the JDK's own code that Java shows above those of the program, without
    // `at java.base/`.
    static void raise(Throwable t, String inside) {
        t.inside = inside;
        throw t;
    }

    // What the static initializers of classes threw, last first.
    static ExceptionInInitializerError failed;

    // The static initializers of the class with the name at `name` failed.
    static void start(Throwable t, int name) {
        // The JVM does not count a message that it wrote itself.
        String m = t instanceof NullPointerException && t.inside != null ? null : t.detailMessage;
        String s = "Exception " + t.getClass().getName();
        ExceptionInInitializerError e = new ExceptionInInitializerError((m == null ? s : s + ": " + m) + " [in thread \"main\"]");
        e.stackTrace = t.lines();
        e.name = name;
        e.next = failed;
        failed = e;
        if (t instanceof Error) throw t;
        throw new ExceptionInInitializerError(t);
    }

    // The program uses such a class again.
    static void again(int name) {
        ExceptionInInitializerError e = failed;
        // With a full stack, `start` can have failed too.
        while (e != null && e.name != name) e = e.next;
        Throwable t = new NoClassDefFoundError("Could not initialize class " + String.at(name));
        t.cause = e;
        raise(t, "");
    }

    // No case of a `switch` fits.
    static void match() {
        raise(new MatchException(null, null), "");
    }

    // A record's accessor threw this while a pattern looked at the record.
    static void wrapped(Throwable t) {
        raise(new MatchException(t.toString(), t), "");
    }

    static void overflow() {
        throw new StackOverflowError();
    }

    // Both are texts in memory; the second can be 0. Both are 0 for the check of `requireNonNull`,
    // and the first is 1 if there is no message.
    static void none(int action, int reason) {
        if (action == 0) raise(new NullPointerException(), "java.util.Objects.requireNonNull(Objects.java:220)");
        String m = action == 1 ? null : String.at(action);
        raise(new NullPointerException(reason == 0 ? m : Text.join(m, String.at(reason))), "");
    }

    static void index(int i, int size) {
        raise(new ArrayIndexOutOfBoundsException("Index " + i + " out of bounds for length " + size), "");
    }

    // An array with a size below 0, or larger than engines can make.
    static void size(int n) {
        if (n >= 0) raise(new OutOfMemoryError(n >= 2147483646 ? "Requested array size exceeds VM limit" : "Java heap space"), "");
        raise(new NegativeArraySizeException(Text.of(n)), "");
    }

    // The arrays between which `System.arraycopy` copies objects, or null.
    static Object from, to;

    static void store(Object value) {
        if (from != null) {
            Object a = from;
            from = null;
            String m = "arraycopy: element type mismatch: can not cast one of the elements of ";
            raise(new ArrayStoreException(m + outer(a) + "[] to the type of the destination array, " + outer(to)), Copy.HERE);
        }
        raise(new ArrayStoreException(nameOf(value)), "");
    }

    static void divide() {
        raise(new ArithmeticException("/ by zero"), "");
    }

    // An index or a range of a string. `where` is what the JDK's own code adds to the stack, or null where we
    // leave that out.
    static void outside(int i, int size, String where) {
        raise(new StringIndexOutOfBoundsException("Index " + i + " out of bounds for length " + size),
            where == null ? "" : checks("Index(Preconditions.java:106)", "Index(Preconditions.java:302)\njava.lang.String.checkIndex(String.java:4904)\n") + where);
    }

    static void range(int from, int to, int size, String where) {
        raise(new StringIndexOutOfBoundsException(ends(from, to, size)),
            where == null ? "" : checks("FromToIndex(Preconditions.java:112)", "FromToIndex(Preconditions.java:349)\njava.lang.String.checkBoundsBeginEnd(String.java:4937)\n") + where);
    }

    // The same for a start and a number of characters.
    static void count(int from, int count, int size) {
        raise(new StringIndexOutOfBoundsException(size(from, count, size)), "");
    }

    static String checks(String a, String b) {
        String p = "jdk.internal.util.Preconditions";
        return p + "$1.apply(Preconditions.java:55)\n" + p + "$1.apply(Preconditions.java:52)\n" + p + "$4.apply(Preconditions.java:213)\n" + p
            + "$4.apply(Preconditions.java:210)\n" + p + ".outOfBounds(Preconditions.java:98)\n" + p + ".outOfBoundsCheck" + a + "\n" + p + ".check" + b;
    }

    // What the checks of `Objects` say.
    static void range(String m, String kind, int from, int check) {
        String p = "jdk.internal.util.Preconditions";
        raise(new IndexOutOfBoundsException(m), p + ".outOfBounds(Preconditions.java:100)\n" + p + ".outOfBoundsCheck" + kind + "(Preconditions.java:" + from
            + ")\n" + p + ".check" + kind + "(Preconditions.java:" + check + ")");
    }

    static String ends(long from, long to, long size) {
        return "Range [" + from + ", " + to + ") out of bounds for length " + size;
    }

    static String size(long from, long count, long size) {
        return "Range [" + from + ", " + from + " + " + count + ") out of bounds for length " + size;
    }

    static void bounds(String m) {
        raise(new IndexOutOfBoundsException(m), "");
    }

    static void place(int i, int size) {
        bounds("Index: " + i + ", Size: " + size);
    }

    static void element() {
        raise(new NoSuchElementException(), "");
    }

    static void state() {
        raise(new IllegalStateException(), "");
    }

    static void changed() {
        raise(new ConcurrentModificationException(), "");
    }

    // Something that Qahwa cannot do yet and only finds out while the program runs.
    static void later(String what) {
        raise(new Error("not supported yet by Qahwa: " + what), "");
    }

    static void unsupported(String m) {
        raise(new UnsupportedOperationException(m), "");
    }

    static void argument(String m) {
        raise(new IllegalArgumentException(m), "");
    }

    static void arithmetic(String m) {
        raise(new ArithmeticException(m), "");
    }

    static void codePoint(int c) {
        String s = Integer.toHexString(c);
        Chars d = s.text();
        Chars u = Mem.chars(s.length);
        for (int i = 0; i < s.length; i++) Mem.set(u, i, Mem.get(d, i) >= 'a' ? Mem.get(d, i) - 32 : Mem.get(d, i));
        argument("Not a valid Unicode code point: 0x" + new String(u, s.length));
    }

    // What an array of objects holds, by the name that the JVM uses.
    static String outer(Object a) {
        String s = nameOf(a);
        return s.charAt(1) == '[' ? s.substring(1) : Class.element(s, 1);
    }

    // For null where the JDK's own code has other names than ours.
    static void nothing(String m) {
        raise(new NullPointerException(m), "");
    }

    static String nameOf(Object o) {
        return String.at(Mem.name(Mem.number(o)));
    }

    static void cast(Object value, int to) {
        String a = nameOf(value), b = String.at(to);
        boolean x = own(a), y = own(b);
        String where = x == y ? a + " and " + b + " are" + place(x) : a + " is" + place(x) + "; " + b + " is" + place(y);
        raise(new ClassCastException("class " + a + " cannot be cast to class " + b + " (" + where + ")"), "");
    }

    static String place(boolean library) {
        return library ? " in module java.base of loader 'bootstrap'" : " in unnamed module of loader 'app'";
    }

    // Does the name of a class, or of the elements of an array, belong to the JDK?
    static boolean own(String name) {
        Chars c = name.text();
        int i = 0, n = Mem.size(c);
        while (i < n && Mem.get(c, i) == '[') i++;
        if (i > 0 && i == n - 1) return true;
        if (i > 0) i++;
        return i + 5 < n && Mem.get(c, i) == 'j' && Mem.get(c, i + 1) == 'a' && Mem.get(c, i + 2) == 'v' && Mem.get(c, i + 3) == 'a' && Mem.get(c, i + 4) == '.';
    }
}
