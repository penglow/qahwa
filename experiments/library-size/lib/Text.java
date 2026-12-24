package lib;

/** Original implementation, from the public API documentation of StringBuilder. */
public final class Text {
    char[] data;
    int size;

    public Text() {
        data = new char[16];
    }

    public Text(String s) {
        data = new char[s.length() + 16];
        append(s);
    }

    public int length() {
        return size;
    }

    public char charAt(int i) {
        checkIndex(i);
        return data[i];
    }

    private void checkIndex(int i) {
        if (i < 0 || i >= size) {
            throw new StringIndexOutOfBoundsException(i);
        }
    }

    private void checkRange(int from, int to) {
        if (from < 0 || from > to || to > size) {
            throw new StringIndexOutOfBoundsException(from);
        }
    }

    void grow(int needed) {
        if (needed > data.length) {
            char[] bigger = new char[Math.max(needed, data.length * 2 + 2)];
            System.arraycopy(data, 0, bigger, 0, size);
            data = bigger;
        }
    }

    public Text append(String s) {
        if (s == null) {
            s = "null";
        }
        int n = s.length();
        grow(size + n);
        s.getChars(0, n, data, size);
        size += n;
        return this;
    }

    public Text append(Object o) {
        return append(String.valueOf(o));
    }

    public Text append(char c) {
        grow(size + 1);
        data[size] = c;
        size++;
        return this;
    }

    public Text append(boolean b) {
        return append(b ? "true" : "false");
    }

    public Text append(int v) {
        int n = Numbers.digits(v);
        grow(size + n);
        Numbers.write(v, data, size + n);
        size += n;
        return this;
    }

    public Text append(long v) {
        return append(Numbers.toString(v));
    }

    private void open(int at, int n) {
        if (at < 0 || at > size) {
            throw new StringIndexOutOfBoundsException(at);
        }
        grow(size + n);
        System.arraycopy(data, at, data, at + n, size - at);
        size += n;
    }

    public Text insert(int at, String s) {
        if (s == null) {
            s = "null";
        }
        int n = s.length();
        open(at, n);
        s.getChars(0, n, data, at);
        return this;
    }

    public Text insert(int at, char c) {
        open(at, 1);
        data[at] = c;
        return this;
    }

    public Text delete(int from, int to) {
        if (to > size) {
            to = size;
        }
        checkRange(from, to);
        System.arraycopy(data, to, data, from, size - to);
        size -= to - from;
        return this;
    }

    public Text deleteCharAt(int i) {
        checkIndex(i);
        return delete(i, i + 1);
    }

    public Text replace(int from, int to, String s) {
        if (to > size) {
            to = size;
        }
        checkRange(from, to);
        int n = s.length();
        int tail = size - to;
        grow(from + n + tail);
        System.arraycopy(data, to, data, from + n, tail);
        s.getChars(0, n, data, from);
        size = from + n + tail;
        return this;
    }

    public void setCharAt(int i, char c) {
        checkIndex(i);
        data[i] = c;
    }

    public void setLength(int n) {
        if (n < 0) {
            throw new StringIndexOutOfBoundsException(n);
        }
        grow(n);
        for (int i = size; i < n; i++) {
            data[i] = 0;
        }
        size = n;
    }

    public Text reverse() {
        for (int i = 0, j = size - 1; i < j; i++, j--) {
            char c = data[i];
            data[i] = data[j];
            data[j] = c;
        }
        // Surrogate pairs were swapped above; put each back in order.
        for (int i = 0; i < size - 1; i++) {
            char low = data[i];
            char high = data[i + 1];
            if (low >= 0xDC00 && low <= 0xDFFF && high >= 0xD800 && high <= 0xDBFF) {
                data[i] = high;
                data[i + 1] = low;
                i++;
            }
        }
        return this;
    }

    public int indexOf(String s, int from) {
        int n = s.length();
        for (int i = Math.max(from, 0); i <= size - n; i++) {
            int k = 0;
            while (k < n && data[i + k] == s.charAt(k)) {
                k++;
            }
            if (k == n) {
                return i;
            }
        }
        return -1;
    }

    public String substring(int from, int to) {
        checkRange(from, to);
        return new String(data, from, to - from);
    }

    public String toString() {
        return new String(data, 0, size);
    }
}
