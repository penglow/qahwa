// Operations that the compiler writes out itself. Addresses are into the module's small linear memory.
class Mem {
    static native int load8(int at);
    static native int load32(int at);
    static native void store8(int at, int value);
    static native void store32(int at, int value);
    static native void copy(int to, int from, int count);

    /** Where a string constant lies, or 0 for null. */
    static native int address(String constant);

    static native int bits(float x);
    static native long bits(double x);
    static native double real(long bits);

    /** Makes room for this many bytes at the end and returns their address. */
    static native int more(int count);

    static native void write(int stream, int at, int count);

    /** Writes the stack of an uncaught exception, at most `room` bytes, and returns its whole length. */
    static native int frames(int which, int at, int room);
}
