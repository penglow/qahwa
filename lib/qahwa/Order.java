package qahwa;

// Puts numbers in order. How the JDK does it cannot be observed.
class Order {
    // Below this many, inserting is faster.
    static final int FEW = 60;

    static void sort(int[] a, int from, int to) {
        int i = from + 1;
        while (i < to && a[i - 1] <= a[i]) i++;
        if (i >= to) return;
        if (to - from < FEW) {
            for (; i < to; i++) {
                int x = a[i];
                int k = i - 1;
                for (; k >= from && a[k] > x; k--) a[k + 1] = a[k];
                a[k + 1] = x;
            }
            return;
        }
        // By one byte after the other, from the lowest. The highest has the sign.
        int n = to - from;
        int[] b = new int[n];
        int[] start = new int[256];
        for (int shift = 0; shift < 32; shift += 8) {
            int flip = shift == 24 ? 128 : 0;
            for (i = 0; i < 256; i++) start[i] = 0;
            for (i = from; i < to; i++) start[(a[i] >>> shift & 255) ^ flip]++;
            // All the same: nothing moves.
            if (start[(a[from] >>> shift & 255) ^ flip] == n) continue;
            int sum = 0;
            for (i = 0; i < 256; i++) {
                int c = start[i];
                start[i] = sum;
                sum += c;
            }
            for (i = from; i < to; i++) b[start[(a[i] >>> shift & 255) ^ flip]++] = a[i];
            Mem.copy(a, from, b, 0, n);
        }
    }

    static void sort(long[] a, int from, int to) {
        int i = from + 1;
        while (i < to && a[i - 1] <= a[i]) i++;
        if (i >= to) return;
        if (to - from < FEW) {
            for (; i < to; i++) {
                long x = a[i];
                int k = i - 1;
                for (; k >= from && a[k] > x; k--) a[k + 1] = a[k];
                a[k + 1] = x;
            }
            return;
        }
        // By one byte after the other, from the lowest. The highest has the sign.
        int n = to - from;
        long[] b = new long[n];
        int[] start = new int[256];
        for (int shift = 0; shift < 64; shift += 8) {
            int flip = shift == 56 ? 128 : 0;
            for (i = 0; i < 256; i++) start[i] = 0;
            for (i = from; i < to; i++) start[((int) (a[i] >>> shift) & 255) ^ flip]++;
            // All the same: nothing moves.
            if (start[((int) (a[from] >>> shift) & 255) ^ flip] == n) continue;
            int sum = 0;
            for (i = 0; i < 256; i++) {
                int c = start[i];
                start[i] = sum;
                sum += c;
            }
            for (i = from; i < to; i++) b[start[((int) (a[i] >>> shift) & 255) ^ flip]++] = a[i];
            Mem.copy(a, from, b, 0, n);
        }
    }

    static void sort(char[] a, int from, int to) {
        int n = to - from;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) b[i] = a[from + i];
        sort(b, 0, n);
        for (int i = 0; i < n; i++) a[from + i] = (char) b[i];
    }

    static void sort(byte[] a, int from, int to) {
        int n = to - from;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) b[i] = a[from + i];
        sort(b, 0, n);
        for (int i = 0; i < n; i++) a[from + i] = (byte) b[i];
    }

    static void sort(short[] a, int from, int to) {
        int n = to - from;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) b[i] = a[from + i];
        sort(b, 0, n);
        for (int i = 0; i < n; i++) a[from + i] = (short) b[i];
    }

    // The bits of a number, with all but the first turned around below 0, have the order of the numbers.
    static void sort(double[] a, int from, int to) {
        int n = to - from;
        long[] b = new long[n];
        for (int i = 0; i < n; i++) {
            long x = Double.doubleToLongBits(a[from + i]);
            b[i] = x ^ x >> 63 >>> 1;
        }
        sort(b, 0, n);
        for (int i = 0; i < n; i++) a[from + i] = Mem.real(b[i] ^ b[i] >> 63 >>> 1);
    }

    // The bits of a number, with all but the first turned around below 0, have the order of the numbers.
    static void sort(float[] a, int from, int to) {
        int n = to - from;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) {
            int x = Float.floatToIntBits(a[from + i]);
            b[i] = x ^ x >> 31 >>> 1;
        }
        sort(b, 0, n);
        for (int i = 0; i < n; i++) a[from + i] = Mem.real(b[i] ^ b[i] >> 31 >>> 1);
    }
}
