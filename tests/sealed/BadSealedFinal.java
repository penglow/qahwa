// final and sealed cannot be combined.
final sealed class BadSealedFinal {
    int value() { return 1; }
}

class BadSealedFinalUser {
    int read(BadSealedFinal value) { return value.value(); }
}
