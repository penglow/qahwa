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

    // Zeros before the first 1, zeros after the last, the number of ones, and division without signs.
    static native int zeros(int x);
    static native int zeros(long x);
    static native int low(int x);
    static native int low(long x);
    static native int ones(int x);
    static native int ones(long x);
    static native int divide(int a, int b);
    static native long divide(long a, long b);
    static native int rest(int a, int b);
    static native long rest(long a, long b);

    static native float abs(float x);
    static native double abs(double x);
    static native float min(float a, float b);
    static native double min(double a, double b);
    static native float max(float a, float b);
    static native double max(double a, double b);
    static native double floor(double x);
    static native double ceil(double x);
    static native double nearest(double x);
    static native double sqrt(double x);

    // Raw arrays. The engine stops the program if a place is outside, so check first.
    static native Chars chars(int size);
    static native Chars data(char[] of);
    static native int size(Chars a);
    static native char get(Chars a, int i);
    static native void set(Chars a, int i, int c);
    static native void copy(Chars to, int at, Chars from, int start, int count);
    // The boxes of small numbers that everybody shares, from -128 on or from the character 0. `run` makes the 256 of a kind that is used.
    static native Byte sharedByte(int i);
    static native Short sharedShort(int i);
    static native Integer sharedInt(int i);
    static native Long sharedLong(int i);
    static native Character sharedChar(int i);
    // Between Java arrays, also after checking.
    static native void copy(boolean[] to, int at, boolean[] from, int start, int count);
    static native void copy(byte[] to, int at, byte[] from, int start, int count);
    static native void copy(short[] to, int at, short[] from, int start, int count);
    static native void copy(char[] to, int at, char[] from, int start, int count);
    static native void copy(int[] to, int at, int[] from, int start, int count);
    static native void copy(long[] to, int at, long[] from, int start, int count);
    static native void copy(float[] to, int at, float[] from, int start, int count);
    static native void copy(double[] to, int at, double[] from, int start, int count);
    // This one does not check whether the array takes the objects.
    static native void copy(Object[] to, int at, Object[] from, int start, int count);
    // Nor does this one. The engine stops the program if the place is outside.
    static native void put(Object[] to, int at, Object value);
    // A new array of the class with this number, which holds objects.
    static native Object[] array(int number, int size);
    // Is `i` negative or not below `size`?
    static native boolean outside(int i, int size);

    // The number of the class of an object, how many there are, and where the text with its name is.
    static native int number(Object o);
    static native int classes();
    static native int name(int number);
    // Bits for each class number: 1 interface, 2 array, 4 primitive, 8 enum, 16 record;
    // above bit 5 is (component class number + 1), or 0.
    static native int facts(int number);
    // Is the class with this number a supertype of the class with number `of`?
    static native boolean instance(int number, int of);
    // The constants of an enum class by class number, or null.
    static native Object[] constants(int number);
    // The hidden hash, 0 until there is one.
    static native int hash(Object o);
    static native void hash(Object o, int hash);
    // A shallow copy of the object if its class is Cloneable, or null.
    static native Object copyObject(Object o);
    // Called when a native method of a program is invoked.
    static void link(String m) {
        throw new UnsatisfiedLinkError(m);
    }

    static native void write(int stream, int at, int count);
    // Notes where the program is.
    static native Trace trace();
    // Writes the lines of a stack, at most `room` bytes, and returns their whole length. The constructors that made
    // an object of the class with this number are left out.
    static native int frames(Trace trace, int number, int at, int room);
    // The time in milliseconds since 1970 (0), or in nanoseconds from any start (1).
    static native double clock(int kind);
    // Any number from 0 to below 1.
    static native double random();
    // Puts at most this many bytes of the input at `at`. Returns how many, and 0 at the end.
    // With count 0, asks how much is ready. With -1, skips at bytes. Both give -1 if unknown.
    static native int read(int at, int count);
    // Ends the program. No `finally` runs.
    static native void exit(int status);
}
