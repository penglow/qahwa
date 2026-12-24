package qahwa;

// Takes multiples of half pi from an angle; from fdlibm, like `Sun`, whose notice also counts here.
class Angle {
    // What is left, in two parts.
    static double high, low;

    static final double HALF_PI = 1.57079632673412561417e+00;
    // The bits of 2 / pi, 24 in each number.
    static final int[] BITS = {
        0xA2F983, 0x6E4E44, 0x1529FC, 0x2757D1, 0xF534DD, 0xC0DB62, 0x95993C, 0x439041, 0xFE5163, 0xABDEBB, 0xC561B7,
        0x246E3A, 0x424DD2, 0xE00649, 0x2EEA09, 0xD1921C, 0xFE1DEB, 0x1CB129, 0xA73EE8, 0x8235F5, 0x2EBB44, 0x84E99C,
        0x7026B4, 0x5F7E41, 0x3991D6, 0x398353, 0x39F49C, 0x845F8B, 0xBDF928, 0x3B1FF8, 0x97FFDE, 0x05980F, 0xEF2F11,
        0x8B5A0A, 0x6D1F6D, 0x367ECF, 0x27CB09, 0xB74F46, 0x3F669E, 0x5FEA2D, 0x7527BA, 0xC7EBE5, 0xF17B3D, 0x0739F7,
        0x8A5292, 0xEA6BFB, 0x5FB11F, 0x8D5D08, 0x560330, 0x46FC7B, 0x6BABF0, 0xCFBC20, 0x9AF436, 0x1DA9E3, 0x91615E,
        0xE61B08, 0x659985, 0x5F14A0, 0x68408D, 0xFFD880, 0x4D7327, 0x310606, 0x1556CA, 0x73A8C9, 0x60E27B, 0xC08C6B
    };
    // Half pi in parts of 24 bits.
    static final double[] PARTS = {
        1.57079625129699707031e+00, 7.54978941586159635335e-08, 5.39030252995776476554e-15, 3.28200341580791294123e-22,
        1.27065575308067607349e-29, 1.22933308981111328932e-36, 2.73370053816464559624e-44, 2.16741683877804819444e-51
    };

    // Returns how many times half pi it took, or that modulo 8.
    static int reduce(double x) {
        int h = Sun.high(x) & 0x7fffffff;
        double a = Mem.abs(x);
        low = 0;
        high = x;
        if (h <= 0x3fe921fb) return 0;
        if (h >= 0x7ff00000) {
            high = 0.0 / 0.0;
            return 0;
        }
        int n;
        if (h < 0x4002d97c) {
            n = 1;
            double z = a - HALF_PI, t = 6.07710050650619224932e-11;
            if (h == 0x3ff921fb) {
                z -= 6.07710050630396597660e-11;
                t = 2.02226624879595063154e-21;
            }
            high = z - t;
            low = z - high - t;
        } else if (h <= 0x413921fb) {
            n = (int) (a * 6.36619772367581382433e-01 + 0.5);
            double r = a - n * HALF_PI, w = n * 6.07710050650619224932e-11;
            high = r - w;
            // As many bits were lost as the difference of the exponents says; then the next part of half pi counts.
            if ((h >> 20) - (Sun.high(high) >> 20 & 0x7ff) > 16) {
                double t = r;
                w = n * 6.07710050630396597660e-11;
                r = t - w;
                w = n * 2.02226624879595063154e-21 - (t - r - w);
                high = r - w;
                if ((h >> 20) - (Sun.high(high) >> 20 & 0x7ff) > 49) {
                    t = r;
                    w = n * 2.02226624871116645580e-21;
                    r = t - w;
                    w = n * 8.47842766036889956997e-32 - (t - r - w);
                    high = r - w;
                }
            }
            low = r - high - w;
        } else {
            n = far(a, h);
        }
        if (x < 0) {
            high = -high;
            low = -low;
            return -n;
        }
        return n;
    }

    // For large angles: multiply by the part of 2 / pi that matters.
    static int far(double a, int h) {
        double[] x = new double[3], f = new double[20], q = new double[20];
        int[] iq = new int[20];
        int e = (h >> 20) - 1046;
        double z = Sun.with(a, h - (e << 20));
        for (int i = 0; i < 2; i++) {
            x[i] = (int) z;
            z = (z - x[i]) * 0x1p24;
        }
        x[2] = z;
        int last = 2;
        while (x[last] == 0) last--;
        int first = e - 3 < 0 ? 0 : (e - 3) / 24, q0 = e - 24 * (first + 1);
        for (int i = 0; i <= last + 4; i++) f[i] = first - last + i < 0 ? 0 : BITS[first - last + i];
        for (int i = 0; i <= 4; i++) q[i] = sum(x, f, last, i);
        int jz = 4, n, sign;
        while (true) {
            z = q[jz];
            for (int i = 0, j = jz; j > 0; i++, j--) {
                double w = (int) (0x1p-24 * z);
                iq[i] = (int) (z - 0x1p24 * w);
                z = q[j - 1] + w;
            }
            z = Real.scale(z, q0);
            z -= 8.0 * Mem.floor(z * 0.125);
            n = (int) z;
            z -= n;
            sign = 0;
            if (q0 > 0) {
                int i = iq[jz - 1] >> 24 - q0;
                n += i;
                iq[jz - 1] -= i << 24 - q0;
                sign = iq[jz - 1] >> 23 - q0;
            } else if (q0 == 0) {
                sign = iq[jz - 1] >> 23;
            } else if (z >= 0.5) {
                sign = 2;
            }
            if (sign > 0) {
                n++;
                boolean carry = false;
                for (int i = 0; i < jz; i++) {
                    int j = iq[i];
                    if (carry) {
                        iq[i] = 0xffffff - j;
                    } else if (j != 0) {
                        carry = true;
                        iq[i] = 0x1000000 - j;
                    }
                }
                if (q0 > 0) iq[jz - 1] &= 0xffffff >> q0;
                if (sign == 2) {
                    z = 1 - z;
                    if (carry) z -= Real.scale(1, q0);
                }
            }
            if (z != 0) break;
            int any = 0;
            for (int i = jz - 1; i >= 4; i--) any |= iq[i];
            if (any != 0) break;
            // Nothing is left: more bits of 2 / pi are needed.
            int k = 1;
            while (iq[4 - k] == 0) k++;
            for (int i = jz + 1; i <= jz + k; i++) {
                f[last + i] = BITS[first + i];
                q[i] = sum(x, f, last, i);
            }
            jz += k;
        }
        if (z == 0) {
            jz--;
            q0 -= 24;
            while (iq[jz] == 0) {
                jz--;
                q0 -= 24;
            }
        } else {
            z = Real.scale(z, -q0);
            if (z >= 0x1p24) {
                double w = (int) (0x1p-24 * z);
                iq[jz] = (int) (z - 0x1p24 * w);
                jz++;
                q0 += 24;
                iq[jz] = (int) w;
            } else {
                iq[jz] = (int) z;
            }
        }
        double w = Real.scale(1, q0);
        for (int i = jz; i >= 0; i--) {
            q[i] = w * iq[i];
            w *= 0x1p-24;
        }
        for (int i = jz; i >= 0; i--) {
            w = 0;
            for (int k = 0; k <= 4 && k <= jz - i; k++) w += PARTS[k] * q[i + k];
            f[jz - i] = w;
        }
        w = 0;
        for (int i = jz; i >= 0; i--) w += f[i];
        high = sign == 0 ? w : -w;
        w = f[0] - w;
        for (int i = 1; i <= jz; i++) w += f[i];
        low = sign == 0 ? w : -w;
        return n & 7;
    }

    static double sum(double[] x, double[] f, int last, int i) {
        double w = 0;
        for (int j = 0; j <= last; j++) w += x[j] * f[last + i - j];
        return w;
    }
}
