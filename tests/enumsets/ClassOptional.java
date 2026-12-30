import java.util.*;

class ClassOptional {
    enum Body {
        A { public String toString() { return "a"; } },
        B
    }
    interface Named { }
    static class Nested { }
    class Inner { }

    static void show(String label, Class<?> c) {
        System.out.println(label + " name=" + c.getName() + " pkg='" + c.getPackageName() + "' anon=" + c.isAnonymousClass());
    }

    public static void main(String[] args) {
        show("string", String.class);
        show("integer", Integer.class);
        show("entry", Map.Entry.class);
        show("custom", ClassOptional.class);
        show("nested", Nested.class);
        show("inner", Inner.class);
        show("named", Named.class);
        show("body", Body.class);
        show("body const", Body.A.getClass());
        show("body plain", Body.B.getClass());
        show("int", int.class);
        show("void", void.class);
        show("int[]", int[].class);
        show("int[][]", int[][].class);
        show("string[]", String[].class);
        show("body[]", Body[].class);
        Object anon = new Object() { };
        show("anon", anon.getClass());
        class Local { }
        show("local", Local.class);
        Runnable lambda = () -> { };
        System.out.println("lambda anon " + lambda.getClass().isAnonymousClass() + " pkg='" + lambda.getClass().getPackageName() + "'");
        System.out.println("packages " + Map.class.getPackageName() + " " + ArrayList.class.getPackageName() + " " + Map.Entry.class.getPackageName());
        System.out.println("arrays " + String[][].class.getPackageName() + " " + Map.Entry[].class.getPackageName() + " " + int[].class.getPackageName());
        System.out.println("anon checks " + anon.getClass().isAnonymousClass() + " " + Body.A.getClass().isAnonymousClass() + " " + Body.class.isAnonymousClass());
    }
}
