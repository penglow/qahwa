// A sealed interface is not a functional interface, so a lambda is rejected.
sealed interface Op permits Only {
    int apply(int x);
}

final class Only implements Op {
    public int apply(int x) { return x + 1; }
}

class BadSealedLambda {
    Op twice = x -> x * 2;
}
