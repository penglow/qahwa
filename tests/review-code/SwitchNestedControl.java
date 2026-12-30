public class SwitchNestedControl {
    static final StringBuilder log = new StringBuilder();

    record Box(Object v) {}

    static String withTryFinally(Object o) {
        try {
            return switch (o) {
                case Box(String s) when check("g1") -> {
                    log.append("arm1;");
                    yield "S:" + s;
                }
                case Box(Integer i) -> {
                    log.append("arm2;");
                    if (i == 0) throw new IllegalStateException("zero");
                    yield "I:" + i;
                }
                case null -> {
                    log.append("null;");
                    yield "N";
                }
                default -> {
                    log.append("def;");
                    yield "D";
                }
            };
        } catch (IllegalStateException e) {
            log.append("catch;");
            return "ERR:" + e.getMessage();
        } finally {
            log.append("finally;");
        }
    }

    static boolean check(String s) {
        log.append(s).append(";");
        return true;
    }

    static int inLoop(Object[] arr) {
        int sum = 0;
        outer:
        for (int i = 0; i < arr.length; i++) {
            switch (arr[i]) {
                case Integer n when n < 0 -> {
                    log.append("skip;");
                    continue;
                }
                case Integer n when n == 99 -> {
                    log.append("break;");
                    break outer;
                }
                case Integer n -> sum += n;
                case Box(Integer n) -> {
                    if (n == 5) {
                        log.append("ret;");
                        return sum + 100;
                    }
                    sum += n * 2;
                }
                case null -> log.append("n;");
                default -> log.append("o;");
            }
            log.append("after;");
        }
        return sum;
    }

    static int yieldFromNested(Object a, Object b) {
        return switch (a) {
            case Box(var x) -> switch (b) {
                case String s -> s.length() + (x instanceof Integer n ? n : 0);
                case null -> -1;
                default -> 1;
            };
            case String s -> {
                int k = 0;
                for (int i = 0; i < s.length(); i++) {
                    k += switch (b) {
                        case Integer n -> n;
                        default -> 1;
                    };
                }
                yield k;
            }
            default -> 0;
        };
    }

    public static void main(String[] args) {
        Object[] vals = { new Box("hi"), new Box(3), new Box(0), null, "x" };
        for (Object v : vals) {
            log.setLength(0);
            System.out.println(withTryFinally(v) + " | " + log);
        }
        log.setLength(0);
        System.out.println("loop=" + inLoop(new Object[] { 1, -2, new Box(3), null, "z", 99, 1000 }) + " | " + log);
        log.setLength(0);
        System.out.println("loop2=" + inLoop(new Object[] { 2, new Box(5), 10 }) + " | " + log);
        System.out.println("yn1=" + yieldFromNested(new Box(10), "abc"));
        System.out.println("yn2=" + yieldFromNested(new Box("x"), null));
        System.out.println("yn3=" + yieldFromNested("abcd", 3));
    }
}
