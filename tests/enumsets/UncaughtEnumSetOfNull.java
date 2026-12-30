import java.util.*;

class UncaughtEnumSetOfNull {
    enum Color { RED, GREEN }

    public static void main(String[] args) {
        System.out.println("before " + EnumSet.of(Color.RED));
        EnumSet<Color> bad = EnumSet.of((Color) null);
        System.out.println("bad " + bad);
    }
}
