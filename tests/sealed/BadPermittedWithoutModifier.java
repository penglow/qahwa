// A direct subclass of a sealed interface must be final, sealed or non-sealed.
sealed interface BadPermittedWithoutModifier permits Impl {
    int value();
}

class Impl implements BadPermittedWithoutModifier {
    public int value() { return 3; }
}
