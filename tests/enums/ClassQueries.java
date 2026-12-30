// Class objects of enums, constants with bodies and anonymous classes.
class ClassQueries {
    enum Color {
        RED {
            public String toString() {
                return "red";
            }
        },
        GREEN,
        BLUE;
    }

    enum Empty { }

    static class Ordinary { }

    static void show(String label, Class<?> type) {
        System.out.println(label + " name=" + type.getName() + " simple='" + type.getSimpleName()
                + "' text=" + type.toString() + " isEnum=" + type.isEnum());
    }

    public static void main(String[] args) {
        show("color", Color.class);
        show("red body", Color.RED.getClass());
        show("green plain", Color.GREEN.getClass());
        show("empty", Empty.class);
        show("ordinary", Ordinary.class);
        show("string", String.class);
        show("array", Color[].class);
        System.out.println("red instance of color " + Color.class.isInstance(Color.RED));
        System.out.println("red instance of body " + Color.RED.getClass().isInstance(Color.RED));
        System.out.println("string instance of color " + Color.class.isInstance("RED"));
        System.out.println("null instance " + Color.class.isInstance(null));
        System.out.println("red body is enum class " + (Color.RED.getClass() == Color.class));
        System.out.println("green class same " + (Color.GREEN.getClass() == Color.class));
        System.out.println("blue class same " + (Color.BLUE.getClass() == Color.class));
        System.out.println("red declaring " + Color.RED.getDeclaringClass().getName());
        System.out.println("green declaring " + Color.GREEN.getDeclaringClass().getName());
        System.out.println("red declaring same " + (Color.RED.getDeclaringClass() == Color.class));
        System.out.println("green declaring same " + (Color.GREEN.getDeclaringClass() == Color.class));
        Color[] constants = Color.class.getEnumConstants();
        System.out.println("constants " + constants.length + " " + (constants[0] == Color.RED)
                + " " + (constants[1] == Color.GREEN) + " " + (constants[2] == Color.BLUE));
        Color[] again = Color.class.getEnumConstants();
        System.out.println("fresh constants array " + (constants == again));
        System.out.println("body constants " + Color.RED.getClass().getEnumConstants());
        System.out.println("ordinary constants " + Ordinary.class.getEnumConstants());
        System.out.println("string constants " + String.class.getEnumConstants());
        System.out.println("empty constants " + Empty.class.getEnumConstants().length);
        System.out.println("array of enum " + Color[].class.isEnum() + " simple='" + Color[].class.getSimpleName() + "'");
        System.out.println("string name " + String.class.getSimpleName() + " enum=" + String.class.isEnum());
        System.out.println("ordinary class " + Ordinary.class.getName() + " enum=" + Ordinary.class.isEnum());
        Object anonymous = new Object() { };
        show("anonymous", anonymous.getClass());
    }
}
