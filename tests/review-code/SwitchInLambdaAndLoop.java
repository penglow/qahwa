import java.util.function.*;

public class SwitchInLambdaAndLoop {
    record Pair(int a, String b) {}

    static String run(Object o, int mult) {
        Function<Object, String> fn = x -> switch (x) {
            case null -> "null*" + mult;
            case Pair(int a, String b) when a > mult -> "big:" + b;
            case Pair(int a, var b) -> "pair:" + (a * mult) + ":" + b;
            case String s -> {
                String res = "";
                for (int i = 0; i < mult; i++) {
                    res += switch (s) {
                        case "a" -> "A";
                        case "b" -> "B";
                        default -> s;
                    };
                }
                yield res;
            }
            default -> "other";
        };
        return fn.apply(o);
    }

    static Function<Object, Function<Object, String>> nested(String tag) {
        return a -> b -> switch (a) {
            case String s -> switch (b) {
                case Integer i when i > 0 -> tag + ":" + s + ":" + i;
                case null -> tag + ":" + s + ":null";
                default -> tag + ":" + s + ":?";
            };
            case Pair(int x, String y) -> tag + ":" + x + ":" + y + ":" + b;
            case null -> tag + ":null:" + b;
            default -> tag + ":other";
        };
    }

    static int streamSwitch(Object[] items) {
        return java.util.Arrays.stream(items).mapToInt(o -> switch (o) {
            case null -> 0;
            case Integer i -> i;
            case String s -> s.length();
            case Pair(int a, String b) -> a + (b == null ? 0 : b.length());
            default -> -1;
        }).sum();
    }

    public static void main(String[] args) {
        System.out.println(run(null, 2));
        System.out.println(run(new Pair(5, "hi"), 3));
        System.out.println(run(new Pair(2, "lo"), 3));
        System.out.println(run("a", 3));
        System.out.println(run("b", 2));
        System.out.println(run("c", 2));
        System.out.println(run(42, 1));

        var n = nested("TAG");
        System.out.println(n.apply("hi").apply(5));
        System.out.println(n.apply("hi").apply(-1));
        System.out.println(n.apply("hi").apply(null));
        System.out.println(n.apply(new Pair(1, "p")).apply("q"));
        System.out.println(n.apply(null).apply(9));
        System.out.println(n.apply(3.14).apply(0));

        System.out.println("sum=" + streamSwitch(new Object[] { null, 5, "abc", new Pair(2, "xy"), new Pair(1, null), 1.0 }));
    }
}
