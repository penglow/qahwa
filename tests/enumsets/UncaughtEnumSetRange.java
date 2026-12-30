import java.util.*;

class UncaughtEnumSetRange {
    enum Color { RED, GREEN, BLUE }

    public static void main(String[] args) {
        EnumSet<Color> set = EnumSet.range(Color.RED, Color.GREEN);
        System.out.println("set " + set);
        EnumSet<Color> bad = EnumSet.range(Color.BLUE, Color.RED);
        System.out.println("bad " + bad);
    }
}
