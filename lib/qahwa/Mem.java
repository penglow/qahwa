package qahwa;

// Operations that the compiler writes out itself. Addresses are into the module's small linear memory.
class Mem {
    static native int load8(int at);
    static native int load32(int at);
    static native void store8(int at, int value);
    static native void store32(int at, int value);
    static native void copy(int to, int from, int count);
    // Makes room for this many bytes at the end and returns their address.
    static native int more(int count);

    static native int bits(float x);
    static native long bits(double x);
    static native float real(int bits);
    static native double real(long bits);

    // Raw arrays. The engine stops the program if a place is outside, so check first.
    static native Chars chars(int size);
    static native Chars data(char[] of);
    static native int size(Chars a);
    static native char get(Chars a, int i);
    static native void set(Chars a, int i, int c);
    static native void copy(Chars to, int at, Chars from, int start, int count);
    // Is `i` negative or not below `size`?
    static native boolean outside(int i, int size);

    // The number of the class of an object, how many there are, and where the text with its name is.
    static native int number(Object o);
    static native int classes();
    static native int name(int number);
    // The hidden hash, 0 until there is one.
    static native int hash(Object o);
    static native void hash(Object o, int hash);

    static native void write(int stream, int at, int count);
    // Ends the program with the failure noted in `Fail`.
    static native void raise();
    // Writes the stack of an uncaught exception, at most `room` bytes, and returns its whole length.
    static native int frames(int which, int at, int room);
}
