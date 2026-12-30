import java.util.*;

@SuppressWarnings({ "unchecked", "rawtypes" })
class ClassMembers {
    enum Color { RED, GREEN, BLUE}
    enum Empty { }
    interface Named { }
    static class Inner implements Named { }
    static class Outer { static class Nested { } }

    static void show(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Class<?>[] types = {
            int.class, long.class, boolean.class, void.class,
            int[].class, int[][].class, String[].class, Color[].class, Color[][].class,
            String.class, Color.class, Empty.class, Inner.class, Outer.Nested.class,
            Object.class, Runnable.class, int.class, Color.RED.getClass()
        };
        for (Class<?> c : types) {
            System.out.println("type " + c.getName() + " -> " + c.getTypeName());
        }
        System.out.println("new array type " + new String[0].getClass().getTypeName());
        System.out.println("new int array type " + new int[0][0].getClass().getTypeName());
        System.out.println("new enum array type " + new Color[0].getClass().getTypeName());
        Object anonymous = new Object() { };
        System.out.println("anonymous type " + anonymous.getClass().getTypeName());

        show("cast same", () -> System.out.println(Color.class.cast(Color.RED)));
        show("cast null", () -> System.out.println(Color.class.cast(null)));
        show("cast interface", () -> System.out.println(Named.class.cast(new Inner()).getClass().getName()));
        show("cast object", () -> System.out.println(Object.class.cast("text")));
        show("cast string to color", () -> System.out.println(Color.class.cast("RED")));
        show("cast color to string", () -> System.out.println(String.class.cast(Color.RED)));
        show("cast color again", () -> System.out.println(Color.class.cast(Color.RED)));
        show("cast int", () -> System.out.println(int.class.cast("x")));
        show("cast int null", () -> System.out.println(int.class.cast(null)));
        show("cast array good", () -> System.out.println(String[].class.cast(new String[0]).length));
        show("cast array bad", () -> System.out.println(String[].class.cast(new Object[0])));
        show("cast array element bad", () -> System.out.println(Object[].class.cast(new int[0])));
        show("cast primitive array", () -> System.out.println(int[].class.cast(new long[0])));

        Color[] all = Color.class.getEnumConstants();
        Color[] again = Color.class.getEnumConstants();
        System.out.println("constants " + all.length + " " + Arrays.toString(all) + " fresh " + (all != again) + " same " + (all[0] == again[0]));
        System.out.println("empty constants " + Empty.class.getEnumConstants().length + " " + (Empty.class.getEnumConstants() != Empty.class.getEnumConstants()));
        System.out.println("non enum " + Inner.class.getEnumConstants() + " " + Object.class.getEnumConstants() + " " + int.class.getEnumConstants() + " " + Color[].class.getEnumConstants());
        System.out.println("plain red constants " + (Color.RED.getClass().getEnumConstants() != null));
        System.out.println("enum class " + Color.class.isEnum() + " " + Empty.class.isEnum() + " " + Color[].class.isEnum() + " " + int.class.isEnum());
        System.out.println("instance " + Color.class.isInstance(Color.RED) + " " + Color.class.isInstance("RED") + " " + Color[].class.isInstance(new Color[0]) + " " + int.class.isInstance(3));
        System.out.println("modified " + all[1] + " " + Color.class.getEnumConstants()[1]);
        all[1] = Color.BLUE;
        System.out.println("modified array " + Arrays.toString(all) + " again " + Arrays.toString(Color.class.getEnumConstants()));
    }
}
