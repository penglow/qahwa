public class SwitchExhaustiveNull {
    sealed interface S permits A, B {}
    record A(String x) implements S {}
    record B(int y) implements S {}

    enum E { ONE, TWO, THREE }

    static String sNoNull(S s) {
        try {
            return switch (s) {
                case A(var x) -> "A:" + x;
                case B(int y) -> "B:" + y;
            };
        } catch (NullPointerException e) {
            return "NPE";
        }
    }

    static String sWithNull(S s) {
        return switch (s) {
            case null -> "NULL";
            case A(var x) -> "A:" + x;
            case B(int y) -> "B:" + y;
        };
    }

    static String eWithNullAndDefault(E e) {
        return switch (e) {
            case null -> "NULL";
            default -> "DEF:" + e;
        };
    }

    static String strWithNullAndDefault(String s) {
        return switch (s) {
            case null -> "NULL";
            default -> "DEF:" + s;
        };
    }

    static String intWithNullAndDefault(Integer i) {
        return switch (i) {
            case null -> "NULL";
            default -> "DEF:" + i;
        };
    }

    static String enumNoNull(E e) {
        try {
            return switch (e) {
                case ONE -> "1";
                case TWO -> "2";
                case THREE -> "3";
            };
        } catch (NullPointerException e1) {
            return "NPE";
        }
    }

    static String enumPatternNull(E e) {
        return switch (e) {
            case ONE -> "1";
            case E x when x == E.TWO -> "2";
            case null -> "NULL";
            case E x -> "3:" + x;
        };
    }

    public static void main(String[] args) {
        System.out.println(sNoNull(null));
        System.out.println(sNoNull(new A("hi")));
        System.out.println(sWithNull(null));
        System.out.println(sWithNull(new B(4)));
        System.out.println(eWithNullAndDefault(null));
        System.out.println(eWithNullAndDefault(E.ONE));
        System.out.println(strWithNullAndDefault(null));
        System.out.println(strWithNullAndDefault("abc"));
        System.out.println(intWithNullAndDefault(null));
        System.out.println(intWithNullAndDefault(7));
        System.out.println(enumNoNull(null));
        System.out.println(enumNoNull(E.TWO));
        System.out.println(enumPatternNull(null));
        System.out.println(enumPatternNull(E.ONE));
        System.out.println(enumPatternNull(E.TWO));
        System.out.println(enumPatternNull(E.THREE));
    }
}
