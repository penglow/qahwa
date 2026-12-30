public class SwitchEnumQualified {
    static int eInit = 0;

    enum Color {
        RED { int code() { return 10; } },
        GREEN { int code() { return 20; } },
        BLUE { int code() { return 30; } };
        static { eInit++; System.out.println("Color init"); }
        int code() { return 0; }
    }

    enum Size { S, M, L }

    sealed interface Tag permits TagA, ColorTag {}
    record TagA(String s) implements Tag {}
    enum ColorTag implements Tag { X, Y }

    static String matchObj(Object o) {
        return switch (o) {
            case Color.RED -> "C.RED";
            case Size.M -> "S.M";
            case Color.GREEN -> "C.GREEN";
            case Color c -> "C:" + c.name() + ":" + c.code();
            case Size s -> "S:" + s.name();
            case null -> "NULL";
            default -> "OTHER:" + o.getClass().getSimpleName();
        };
    }

    static String matchTag(Tag t) {
        return switch (t) {
            case ColorTag.X -> "TX";
            case ColorTag.Y -> "TY";
            case TagA(String s) -> "TA:" + s;
        };
    }

    static String matchEnumSelf(Color c) {
        return switch (c) {
            case Color.RED -> "R";
            case GREEN -> "G";
            case Color x -> "other:" + x;
        };
    }

    static String matchEnumBox(Object o) {
        return switch (o) {
            case Integer i when i == 1 -> "one";
            case Color.BLUE -> "blue";
            case String s -> "str:" + s;
            default -> "def";
        };
    }

    public static void main(String[] args) {
        System.out.println("before eInit=" + eInit);
        System.out.println(matchObj("not enum"));
        System.out.println("after str eInit=" + eInit);
        System.out.println(matchObj(Size.M));
        System.out.println("after size eInit=" + eInit);
        System.out.println(matchObj(null));
        System.out.println("after null eInit=" + eInit);
        System.out.println(matchObj(Color.RED));
        System.out.println(matchObj(Color.BLUE));
        System.out.println(matchObj(Size.S));
        System.out.println(matchTag(ColorTag.X));
        System.out.println(matchTag(ColorTag.Y));
        System.out.println(matchTag(new TagA("z")));
        for (Color c : Color.values()) {
            System.out.println("self=" + matchEnumSelf(c));
        }
        System.out.println(matchEnumBox(1));
        System.out.println(matchEnumBox(2));
        System.out.println(matchEnumBox(Color.BLUE));
        System.out.println(matchEnumBox("hi"));
        System.out.println("end eInit=" + eInit);
    }
}
