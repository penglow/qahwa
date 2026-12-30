// Falling through and out of pattern groups in colon switches.
class FallThrough {
    static String numbers(int n) {
        StringBuilder out = new StringBuilder();
        switch (n) {
            case 1:
                out.append("one;");
            case 2:
                out.append("two;");
                break;
            case 3:
                out.append("three;");
            default:
                out.append("other;");
        }
        return out.toString();
    }

    static String patterns(Object value) {
        StringBuilder out = new StringBuilder();
        switch (value) {
            case null:
                out.append("null;");
                break;
            case String s:
                out.append("str:").append(s).append(";");
            case Long _:
                out.append("after-str-or-long;");
                break;
            case Integer i:
                out.append("int:").append(i).append(";");
                break;
            default:
                out.append("default;");
        }
        return out.toString();
    }

    static String constants(Object value) {
        StringBuilder out = new StringBuilder();
        switch (value) {
            case String s:
                out.append("string(").append(s.length()).append(");");
            default:
                out.append("fallback;");
        }
        return out.toString();
    }

    static int grouped(int n) {
        return switch (n) {
            case 1:
            case 2:
                yield 12;
            case 3:
                yield 3;
            default:
                yield 0;
        };
    }

    public static void main(String[] args) {
        for (int n = 1; n <= 4; n++) {
            System.out.println(n + " -> " + numbers(n) + " | " + grouped(n));
        }
        Object[] values = { null, "abc", 5, 2.5, new Object() };
        for (Object value : values) {
            System.out.println(patterns(value) + " / " + constants(value));
        }
        System.out.println("grouped 2=" + grouped(2));
        System.out.println("patterns int=" + patterns(Integer.valueOf(9)));
    }
}
