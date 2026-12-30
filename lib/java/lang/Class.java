package java.lang;

public final class Class<T> implements java.io.Serializable, java.lang.constant.Constable {
    // By number, made when they are asked for.
    static final Class[] all = new Class[Mem.classes()];

    final int number;
    String name;

    Class(int number) {
        this.number = number;
    }

    static Class of(int number) {
        Class c = all[number];
        if (c == null) {
            c = new Class(number);
            all[number] = c;
        }
        return c;
    }

    public String getName() {
        if (name == null) name = String.at(Mem.name(number));
        return name;
    }

    public String getSimpleName() {
        String s = getName();
        int n = 0;
        while (s.charAt(n) == '[') n++;
        if (n > 0) s = element(s, n);
        s = s.substring(s.lastIndexOf('.') + 1);
        int i = s.lastIndexOf('$');
        // The class of a lambda has its whole name.
        if (s.endsWith("$$Lambda")) return s;
        // `A$B` is B in A, but `$` can also be in a name.
        if (i > 0 && i < s.length - 1) {
            // A class in a method has a number in front, and an anonymous class has only that.
            for (i++; i < s.length && s.charAt(i) <= '9'; i++) { }
            s = s.substring(i);
        }
        return s + "[]".repeat(n);
    }

    static String element(String s, int n) {
        char c = s.charAt(n);
        if (c == 'L') return s.substring(n + 1, s.length - 1);
        return switch (c) {
            case 'I' -> "int";
            case 'J' -> "long";
            case 'Z' -> "boolean";
            case 'C' -> "char";
            case 'D' -> "double";
            case 'F' -> "float";
            case 'B' -> "byte";
            default -> "short";
        };
    }
    public String toString() {
        if (isPrimitive()) return getName();
        return (isInterface() ? "interface " : "class ") + getName();
    }

    public boolean isInstance(Object o) {
        return o != null && Mem.instance(number, Mem.number(o));
    }

    public boolean isInterface() {
        return (Mem.facts(number) & 1) != 0;
    }

    public boolean isArray() {
        return (Mem.facts(number) & 2) != 0;
    }

    public boolean isPrimitive() {
        return (Mem.facts(number) & 4) != 0;
    }

    public boolean isEnum() {
        return (Mem.facts(number) & 8) != 0;
    }

    public boolean isRecord() {
        return (Mem.facts(number) & 16) != 0;
    }

    public Class<?> getComponentType() {
        int c = Mem.facts(number) >>> 5;
        return c == 0 ? null : of(c - 1);
    }

    public T[] getEnumConstants() {
        return (T[]) Mem.constants(number);
    }

    public T cast(Object obj) {
        if (obj != null && !isInstance(obj))
            throw new ClassCastException("Cannot cast " + obj.getClass().getName() + " to " + getName()); //@3492
        return (T) obj;
    }

    public String getTypeName() {
        return isArray() ? getComponentType().getTypeName() + "[]" : getName();
    }

    public String getPackageName() {
        if (isArray()) return getComponentType().getPackageName();
        if (isPrimitive()) return "java.lang";
        String n = getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(0, i);
    }

    public boolean isAnonymousClass() {
        String s = getName();
        int i = s.length() - 1;
        if (s.charAt(i) > '9') return false;
        while (s.charAt(i) >= '0' && s.charAt(i) <= '9') i--;
        return s.charAt(i) == '$';
    }
}
