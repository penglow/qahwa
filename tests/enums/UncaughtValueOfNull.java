// valueOf with a null name.
enum NullColor {
    RED,
    GREEN,
    BLUE;

    boolean warm() {
        return this == RED;
    }

    int weight() {
        return ordinal() + 1;
    }
}
class UncaughtValueOfNull {
    static void report(NullColor c) {
        System.out.println(c.name() + " ordinal=" + c.ordinal() + " warm=" + c.warm()
                + " weight=" + c.weight());
    }
    public static void main(String[] args) {
        NullColor[] all = NullColor.values();
        System.out.println("colors " + all.length);
        for (NullColor c : all) {
            report(c);
        }
        System.out.println("valueOf RED " + NullColor.valueOf("RED"));
        System.out.println("valueOf BLUE " + NullColor.valueOf("BLUE"));
        System.out.println("compare " + NullColor.GREEN.compareTo(NullColor.RED));
        System.out.println("before null");
        String name = null;
        System.out.println("name is " + name);
        System.out.println(NullColor.valueOf(name));
    }
}
