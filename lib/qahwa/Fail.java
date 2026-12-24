package qahwa;

// Failures of a running program. Nothing here returns.
class Fail {
    static String name;
    static String message;
    // The lines of the JDK's own code that Java shows above those of the program.
    static String inside;

    static void raise(String n, String m, String i) {
        name = n;
        message = m;
        inside = i;
        Mem.raise();
    }

    // Both are texts in memory; the second can be 0.
    static void none(int action, int reason) {
        String m = String.at(action);
        raise("java.lang.NullPointerException", reason == 0 ? m : Text.join(m, String.at(reason)), "");
    }

    static void index(int i, int size) {
        raise("java.lang.ArrayIndexOutOfBoundsException", "Index " + i + " out of bounds for length " + size, "");
    }

    static void size(int n) {
        raise("java.lang.NegativeArraySizeException", Text.of(n), "");
    }

    static void store(Object value) {
        raise("java.lang.ArrayStoreException", nameOf(value), "");
    }

    static void divide() {
        raise("java.lang.ArithmeticException", "/ by zero", "");
    }

    static String nameOf(Object o) {
        return String.at(Mem.name(Mem.number(o)));
    }

    static void cast(Object value, int to) {
        String a = nameOf(value), b = String.at(to);
        boolean x = own(a), y = own(b);
        String where = x == y ? a + " and " + b + " are" + place(x) : a + " is" + place(x) + "; " + b + " is" + place(y);
        raise("java.lang.ClassCastException", "class " + a + " cannot be cast to class " + b + " (" + where + ")", "");
    }

    static String place(boolean library) {
        return library ? " in module java.base of loader 'bootstrap'" : " in unnamed module of loader 'app'";
    }

    // Does the name of a class, or of the elements of an array, belong to the JDK?
    static boolean own(String name) {
        Chars c = name.chars();
        int i = 0, n = Mem.size(c);
        while (i < n && Mem.get(c, i) == '[') i++;
        if (i == n - 1) return true;
        if (i > 0) i++;
        return i + 5 < n && Mem.get(c, i) == 'j' && Mem.get(c, i + 1) == 'a' && Mem.get(c, i + 2) == 'v' && Mem.get(c, i + 3) == 'a' && Mem.get(c, i + 4) == '.';
    }
}
