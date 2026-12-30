// A permitted class does not implement the sealed interface.
sealed interface BadInterfacePermitsClass permits Impl {
    int value();
}

class Impl {
    int value() { return 1; }
}
