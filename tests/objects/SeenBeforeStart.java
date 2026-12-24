// The initializers of an interface run before those of the class, and can look at the class's own fields:
// they still have no value then, unless they are constants.
class SeenBeforeStart {
    interface First {
        int SEEN = look("First");

        default void nothing() {}
    }

    static class Sup {
        static int seen = look("Sup");
    }

    static class Holder extends Sup implements First {
        static String text = "text";
        static int number = 5;
        static final int FIXED = 6;
        static final String NAME;
        static {
            NAME = "name";
        }
    }

    static int look(String from) {
        System.out.println(from + ": " + Holder.text + " " + Holder.number + " " + Holder.FIXED + " " + Holder.NAME);
        return 1;
    }

    public static void main(String[] args) {
        new Holder();
        System.out.println(look("main") + First.SEEN);
    }
}
