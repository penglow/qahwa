// A permits clause without the sealed modifier.
class BadPermitsWithoutSealed permits Impl {
    int value() { return 1; }
}

class Impl extends BadPermitsWithoutSealed {}
