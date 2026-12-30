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
        if (isArray()) return getComponentType().getSimpleName() + "[]";
        String s = getName();
        return s.substring(s.length - (Mem.facts(number) >>> 5));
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
        return isArray() ? of((Mem.facts(number) >>> 5) - 1) : null;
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
        return Mem.facts(number) >>> 5 == 0;
    }
}
