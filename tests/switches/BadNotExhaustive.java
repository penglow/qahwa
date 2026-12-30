// A switch expression over a sealed interface misses one permitted class.
sealed interface Option permits Some, None {
    String label();
}

final class Some implements Option {
    public String label() { return "some"; }
}

final class None implements Option {
    public String label() { return "none"; }
}

class BadNotExhaustive {
    static String show(Option option) {
        return switch (option) {
            case Some s -> s.label();
        };
    }
}
