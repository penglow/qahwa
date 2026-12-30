// A permitted class that does not extend the sealed class.
sealed class BadPermitsNotExtend permits Other {
    int value() { return 1; }
}

class Other {
    int other() { return 2; }
}
