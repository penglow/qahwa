package qahwa;

class Mem {
    static native int load8(int at);
    static native int load32(int at);
    static native void store8(int at, int value);
    static native void store32(int at, int value);
    static native void copy(int to, int from, int count);

    
    static native int address(String constant);

    static native int bits(float x);
    static native long bits(double x);
    static native double real(long bits);

    
    static native int more(int count);

    static native void write(int stream, int at, int count);

    
    static native int frames(int which, int at, int room);
}
