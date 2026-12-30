// A local class cannot implement a sealed interface.
sealed interface Root permits Impl {
    int value();
}

final class Impl implements Root {
    public int value() { return 1; }
}

class BadLocalExtendsSealed {
    void make() {
        class Local implements Root {
            public int value() { return 2; }
        }
        System.out.println(new Local().value());
    }
}
