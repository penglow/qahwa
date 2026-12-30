// The same class named twice in a permits clause.
sealed class BadDuplicatePermits permits Impl, Impl {
    int value() { return 1; }
}

final class Impl extends BadDuplicatePermits {}
