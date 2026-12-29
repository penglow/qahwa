package java.nio;

public abstract class Buffer {
    int mark = -1;
    int position;
    int limit;
    int capacity;

    Buffer(int capacity) {
        this.capacity = capacity;
        this.limit = capacity;
    }

    public final int capacity() {
        return capacity;
    }
    public final int position() {
        return position;
    }
    public Buffer position(int newPosition) {
        if (newPosition < 0 || newPosition > limit) throw new IllegalArgumentException("newPosition: " + newPosition);
        position = newPosition;
        if (mark > position) mark = -1;
        return this;
    }
    public final int limit() {
        return limit;
    }
    public Buffer limit(int newLimit) {
        if (newLimit < 0 || newLimit > capacity) throw new IllegalArgumentException("newLimit: " + newLimit);
        limit = newLimit;
        if (position > limit) position = limit;
        if (mark > limit) mark = -1;
        return this;
    }
    public Buffer mark() {
        mark = position;
        return this;
    }
    public Buffer reset() {
        if (mark < 0) throw new IllegalStateException();
        position = mark;
        return this;
    }
    public Buffer clear() {
        position = 0;
        limit = capacity;
        mark = -1;
        return this;
    }
    public Buffer flip() {
        limit = position;
        position = 0;
        mark = -1;
        return this;
    }
    public Buffer rewind() {
        position = 0;
        mark = -1;
        return this;
    }
    public final int remaining() {
        return limit - position;
    }
    public final boolean hasRemaining() {
        return position < limit;
    }
}
