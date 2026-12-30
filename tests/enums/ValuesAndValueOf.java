// valueOf and Enum.valueOf: normal results and their exact failures.
class ValuesAndValueOf {
    enum Color {
        RED {
            public String toString() {
                return "red!";
            }
        },
        GREEN,
        BLUE;
    }

    enum Empty { }

    static void bad(String label, Runnable action) {
        try {
            action.run();
            System.out.println(label + ": no exception");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void main(String[] args) {
        for (String name : new String[] { "RED", "GREEN", "BLUE" }) {
            Color c = Color.valueOf(name);
            System.out.println("lookup " + name + " -> " + c + " name=" + c.name()
                    + " ordinal=" + c.ordinal() + " class=" + c.getClass().getName());
        }
        System.out.println("same red " + (Color.valueOf("RED") == Color.RED));
        System.out.println("enum.valueOf " + Enum.valueOf(Color.class, "BLUE"));
        Color blue = Enum.valueOf(Color.class, "BLUE");
        System.out.println("typed enum.valueOf " + blue.ordinal() + " " + blue.name());
        System.out.println("red text " + Color.RED + " name still " + Color.RED.name());
        bad("unknown", () -> Color.valueOf("PURPLE"));
        bad("lowercase", () -> Color.valueOf("red"));
        bad("empty", () -> Color.valueOf(""));
        bad("null", () -> Color.valueOf(null));
        bad("enum unknown", () -> Enum.valueOf(Color.class, "PURPLE"));
        bad("enum null", () -> Enum.valueOf(Color.class, null));
        bad("empty enum", () -> Empty.valueOf("X"));
        Class raw = Color.RED.getClass();
        bad("body class", () -> Enum.valueOf(raw, "RED"));
        Color[] first = Color.values();
        Color[] second = Color.values();
        System.out.println("values fresh " + (first != second) + " same items " + (first[0] == second[0]));
        first[0] = Color.GREEN;
        System.out.println("values unchanged " + Color.values()[0] + " changed " + first[0]);
        System.out.println("empty values " + Empty.values().length);
        System.out.println("array type " + Color.values().getClass().getName());
        System.out.println("copy " + (Color.values().clone()[2] == Color.BLUE));
    }
}
