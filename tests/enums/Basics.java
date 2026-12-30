// The members that every enum class has (JLS 8.9.3).
class Basics {
    enum Color { RED, GREEN, BLUE }
    enum Size { SMALL, MEDIUM, LARGE }

    static String describe(Color c) {
        if (c == Color.RED) return "warm";
        if (c == Color.GREEN) return "fresh";
        return "calm";
    }

    public static void main(String[] args) {
        Color[] all = Color.values();
        System.out.println("count " + all.length);
        for (Color c : all) {
            System.out.println(c.name() + " " + c.ordinal() + " " + c + " " + describe(c));
        }
        for (String name : new String[] { "RED", "GREEN", "BLUE" }) {
            Color c = Color.valueOf(name);
            System.out.println("valueOf " + name + " -> " + c + " ordinal " + c.ordinal());
        }
        System.out.println("compare equal " + Color.RED.compareTo(Color.RED));
        System.out.println("compare forward " + Color.RED.compareTo(Color.GREEN));
        System.out.println("compare far " + Color.BLUE.compareTo(Color.RED));
        System.out.println("compare backward " + Color.GREEN.compareTo(Color.BLUE));
        Color red = Color.valueOf("RED");
        System.out.println("identity " + (red == Color.RED));
        System.out.println("equals " + red.equals(Color.RED) + " " + red.equals(Color.GREEN));
        int[] counts = new int[Color.values().length];
        counts[Color.BLUE.ordinal()] += 4;
        counts[Color.RED.ordinal()] += 2;
        counts[Color.BLUE.ordinal()] += 1;
        for (Color c : Color.values()) {
            System.out.println("count " + c + " = " + counts[c.ordinal()]);
        }
        Color[] copy = all.clone();
        System.out.println("copy " + java.util.Arrays.toString(copy));
        System.out.println("fresh array " + (all == Color.values()));
        System.out.println("same constant " + (all[0] == Color.values()[0]));
        System.out.println("array class " + all.getClass().getName());
        System.out.println("enum valueOf " + Enum.valueOf(Color.class, "BLUE"));
        System.out.println("declaring class " + Color.RED.getDeclaringClass().getName());
        System.out.println("own class " + (Color.RED.getClass() == Color.class));
        System.out.println("size " + Size.SMALL.name() + " " + Size.valueOf("LARGE").ordinal());
        System.out.println("small compare " + Size.SMALL.compareTo(Size.LARGE));
        System.out.println("string " + Color.GREEN);
        System.out.println("name length " + Color.GREEN.name().length());
        System.out.println("values order " + all[0] + "," + all[1] + "," + all[2]);
    }
}
