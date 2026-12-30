package java.nio;

public abstract class Buffer {
    int position;
    int limit;

    Buffer(int capacity) {
        limit = capacity;
    }

    public final int position() {
        return position;
    }
    public final int remaining() {
        return limit - position;
    }
    public final boolean hasRemaining() {
        return position < limit;
    }
    public native Buffer position(int to);
}
