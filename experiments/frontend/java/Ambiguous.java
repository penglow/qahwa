import module java.base;

class Ambiguous {
    record Pair(int count, String name) {}

    static int run(int a, int b, Object obj) {
        List<List<List<Integer>>> nested = List.of();
        ToIntFunction<List<Integer>> size = List<Integer>::size;
        IntFunction<int[]> array = int[]::new;
        IntUnaryOperator f = (x) -> x + 1;
        int group = (a) + b;
        int cast = (int) -a;
        int right = a > b ? a >> 1 : b >>> 1;
        a >>= 2;
        b >>>= 2;
        String text = """
                a text block
                """;
        return switch (obj) {
            case Pair(int n, String s) when n >= 0 -> n + s.length();
            default -> ((IntUnaryOperator) (x -> x + 1)).applyAsInt(
                    group + cast + right + f.applyAsInt(a + b) + size.applyAsInt(List.of())
                    + nested.size() + array.apply(0).length + text.length());
        };
    }
}
