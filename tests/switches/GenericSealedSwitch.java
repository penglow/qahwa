// Exhaustiveness over a generic sealed interface for different type arguments.
class GenericSealedSwitch {
    sealed interface G<T> permits GA, GB, GC {}
    static final class GA implements G<String> {}
    static final class GB implements G<Integer> {}
    record GC<X>(X value) implements G<X> {}

    static String stringSwitch(G<String> g) {
        return switch (g) {
            case GA a -> "GA";
            case GC(var x) -> "GC:" + x;
        };
    }

    static String integerSwitch(G<Integer> g) {
        return switch (g) {
            case GB b -> "GB";
            case GC(var x) -> "GC:" + x;
        };
    }

    static String wildcardSwitch(G<?> g) {
        return switch (g) {
            case GA a -> "GA";
            case GB b -> "GB";
            case GC(var x) -> "GC:" + x;
        };
    }

    static String numberSwitch(G<? extends Number> g) {
        return switch (g) {
            case GB b -> "GB";
            case GC(var x) -> "GC:" + x;
        };
    }

    static String superSwitch(G<? super String> g) {
        return switch (g) {
            case GA a -> "GA";
            case GC(var x) -> "GC:" + x;
        };
    }

    public static void main(String[] args) {
        System.out.println(stringSwitch(new GA()));
        System.out.println(stringSwitch(new GC<>("text")));
        System.out.println(integerSwitch(new GB()));
        System.out.println(integerSwitch(new GC<>(7)));
        G<?>[] all = { new GA(), new GB(), new GC<>(9), new GC<>("w") };
        for (G<?> g : all) {
            System.out.println(wildcardSwitch(g));
        }
        System.out.println(numberSwitch(new GB()));
        System.out.println(numberSwitch(new GC<>(3.5)));
        System.out.println(superSwitch(new GA()));
        System.out.println(superSwitch(new GC<>(new Object())));
        G<?> wild = new GC<>(new Object());
        System.out.println("is GC=" + (wild instanceof GC<?>));
    }
}
