public class SwitchTypeVarAndWildcard {
    enum E { A, B, C }
    sealed interface S permits R1, R2 {}
    record R1(int x) implements S {}
    record R2(String s) implements S {}

    static <T extends S> String onSealed(T t) {
        return switch (t) {
            case R1(int x) -> "r1:" + x;
            case R2(String s) -> "r2:" + s;
        };
    }

    static <T extends Object & S> String onInter(T t) {
        return switch (t) {
            case R1 r -> "R1:" + r.x();
            case R2 r -> "R2:" + r.s();
        };
    }

    static <T> String onAny(T t) {
        return switch (t) {
            case null -> "NULL";
            case E e when e == E.A -> "EA";
            case E e -> "E:" + e;
            case R1(int x) -> "r1:" + x;
            case String s -> "str:" + s;
            default -> "other:" + t;
        };
    }

    static <T extends Integer> String onBox(T t) {
        return switch (t) {
            case null -> "NULL";
            case Integer i when i == 1 -> "one";
            case Integer i when i == 2 -> "two";
            default -> "d:" + t;
        };
    }

    public static void main(String[] args) {
        System.out.println("onSealed1=" + onSealed(new R1(5)));
        System.out.println("onSealed2=" + onSealed(new R2("hi")));
        System.out.println("onInter1=" + onInter(new R1(7)));
        System.out.println("onInter2=" + onInter(new R2("ok")));
        for (Object o : new Object[] { null, E.A, E.C, new R1(9), "z", 42 }) {
            System.out.println("onAny=" + onAny(o));
        }
        for (Integer i : new Integer[] { null, 1, 2, 3 }) {
            System.out.println("onBox=" + onBox(i));
        }
    }
}
