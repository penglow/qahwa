package java.lang;

public final class Class {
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

    public native String getSimpleName();
    // Objects never have the class of an interface, so far.
    public String toString() {
        return "class " + getName();
    }
}
