// A subclass of a non-sealed class cannot itself be non-sealed.
sealed class Root permits Mid {
    int value() { return 1; }
}

non-sealed class Mid extends Root {}

non-sealed class Leaf extends Mid {}
