import java.util.function.*;

/** JLS 15.27.1: unnamed parameters in lambdas. */
class UnnamedParams {
    interface Two { int f(int a, int b); }
    interface Mixed { String f(String s, int n); }
    public static void main(String[] args) {
        Function<String, Integer> single = _ -> 1;
        Consumer<String> ignore = _ -> {};
        Two both = (_, _) -> 2;
        Two typed = (int _, int _) -> 3;
        Two vars = (var _, var _) -> 4;
        Mixed mixed = (_, n) -> "n" + n;
        Mixed mixed2 = (s, _) -> s + "!";
        ignore.accept("x");
        System.out.println(single.apply("x") + " " + both.f(1, 2) + " " + typed.f(3, 4)
                + " " + vars.f(5, 6) + " " + mixed.f("a", 7) + " " + mixed2.f("b", 8));
        Runnable local = () -> {
            int _ = 5;
            System.out.println("local unnamed");
        };
        local.run();
        System.out.println(new UnnamedParams().withField());
    }
    int value = 10;
    int withField() {
        IntUnaryOperator f = value -> value + 1;
        return f.applyAsInt(5);
    }
}
