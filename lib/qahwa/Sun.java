package qahwa;

// The functions of `Math` that have no exact answer. Java's `StrictMath` has to give the results of fdlibm, version
// 5.3, and so do we; this is a translation of https://www.netlib.org/fdlibm to Java. Its notice:
//
//   Copyright (C) 2004 by Sun Microsystems, Inc. All rights reserved.
//   Permission to use, copy, modify, and distribute this software is freely granted, provided that this notice is
//   preserved.
class Sun {
    static final double HUGE = 1.0e300, LN2_HIGH = 6.93147180369123816490e-01, LN2_LOW = 1.90821492927058770002e-10;
    static final double PI = 3.1415926535897931160E+00, HALF_PI = 1.57079632679489655800e+00, HALF_PI_LOW = 6.12323399573676603587e-17;

    static int high(double x) {
        return (int) (Mem.bits(x) >>> 32);
    }

    static int low(double x) {
        return (int) Mem.bits(x);
    }

    static double of(int high) {
        return Mem.real((long) high << 32);
    }

    // `x` with another upper half, or with 0 as its lower half.
    static double with(double x, int high) {
        return Mem.real((long) high << 32 | Mem.bits(x) & 0xFFFFFFFFL);
    }

    static double cut(double x) {
        return Mem.real(Mem.bits(x) & 0xFFFFFFFF00000000L);
    }

    static double exp(double x) {
        int h = high(x), k = 0;
        boolean minus = h < 0;
        h &= 0x7fffffff;
        if (x != x) return x;
        if (x > 7.09782712893383973096e+02) return 1.0 / 0.0;
        if (x < -7.45133219101941108420e+02) return 0;
        double up = 0, down = 0;
        if (h > 0x3fd62e42) {
            if (h < 0x3FF0A2B2) {
                k = minus ? -1 : 1;
            } else {
                k = (int) (1.44269504088896338700e+00 * x + (minus ? -0.5 : 0.5));
            }
            up = x - k * LN2_HIGH;
            down = k * LN2_LOW;
            x = up - down;
        } else if (h < 0x3e300000) {
            return 1 + x;
        }
        double t = x * x, c = x - t * p(t);
        if (k == 0) return 1 - (x * c / (c - 2.0) - x);
        double y = 1 - (down - x * c / (2.0 - c) - up);
        if (k >= -1021) return with(y, high(y) + (k << 20));
        return with(y, high(y) + (k + 1000 << 20)) * 9.33263618503218878990e-302;
    }

    static double p(double t) {
        return 1.66666666666666019037e-01 + t * (-2.77777777770155933842e-03 + t * (6.61375632143793436117e-05 + t * (-1.65339022054652515390e-06 + t * 4.13813679705723846039e-08)));
    }

    static double expm1(double x) {
        int h = high(x), k = 0;
        boolean minus = h < 0;
        h &= 0x7fffffff;
        if (x != x) return x;
        if (x > 7.09782712893383973096e+02) return 1.0 / 0.0;
        if (minus && h >= 0x4043687A) return -1;
        double c = 0;
        if (h > 0x3fd62e42) {
            if (h < 0x3FF0A2B2) {
                k = minus ? -1 : 1;
            } else {
                k = (int) (1.44269504088896338700e+00 * x + (minus ? -0.5 : 0.5));
            }
            double up = x - k * LN2_HIGH, down = k * LN2_LOW;
            x = up - down;
            c = up - x - down;
        } else if (h < 0x3c900000) {
            return x;
        }
        double half = 0.5 * x, s = x * half;
        double r = 1 + s * (-3.33333333333331316428e-02 + s * (1.58730158725481460165e-03 + s * (-7.93650757867487942473e-05 + s * (4.00821782732936239552e-06 + s * -2.01099218183624371326e-07))));
        double t = 3.0 - r * half, e = s * ((r - t) / (6.0 - x * t));
        if (k == 0) return x - (x * e - s);
        e = x * (e - c) - c;
        e -= s;
        if (k == -1) return 0.5 * (x - e) - 0.5;
        if (k == 1) return x < -0.25 ? -2.0 * (e - (x + 0.5)) : 1 + 2.0 * (x - e);
        double y;
        if (k <= -2 || k > 56) {
            y = 1 - (e - x);
            return with(y, high(y) + (k << 20)) - 1;
        }
        if (k < 20) y = of(0x3ff00000 - (0x200000 >> k)) - (e - x);
        else y = x - (e + of(0x3ff - k << 20)) + 1;
        return with(y, high(y) + (k << 20));
    }

    static double log(double x) {
        int k = 0;
        if (x == 0) return -1.0 / 0.0;
        if (x < 0) return 0.0 / 0.0;
        if (!(x < 1.0 / 0.0)) return x;
        int h = high(x);
        if (h < 0x00100000) {
            k -= 54;
            x *= 0x1p54;
            h = high(x);
        }
        k += (h >> 20) - 1023;
        h &= 0x000fffff;
        int i = h + 0x95f64 & 0x100000;
        x = with(x, h | i ^ 0x3ff00000);
        k += i >> 20;
        double f = x - 1.0;
        if ((0x000fffff & 2 + h) < 3) {
            if (f == 0) return k == 0 ? 0 : k * LN2_HIGH + k * LN2_LOW;
            double r = f * f * (0.5 - 0.33333333333333333 * f);
            return k == 0 ? f - r : k * LN2_HIGH - (r - k * LN2_LOW - f);
        }
        double s = f / (2.0 + f), z = s * s, w = z * z;
        double t1 = w * (3.999999999940941908e-01 + w * (2.222219843214978396e-01 + w * 1.531383769920937332e-01));
        double t2 = z * (6.666666666666735130e-01 + w * (2.857142874366239149e-01 + w * (1.818357216161805012e-01 + w * 1.479819860511658591e-01)));
        double r = t2 + t1;
        if ((h - 0x6147a | 0x6b851 - h) > 0) {
            double half = 0.5 * f * f;
            return k == 0 ? f - (half - s * (half + r)) : k * LN2_HIGH - (half - (s * (half + r) + k * LN2_LOW) - f);
        }
        return k == 0 ? f - s * (f - r) : k * LN2_HIGH - (s * (f - r) - k * LN2_LOW - f);
    }

    static double log10(double x) {
        if (!(x > 0 && x < 1.0 / 0.0)) return log(x);
        int k = 0, h = high(x);
        if (h < 0x00100000) {
            k -= 54;
            x *= 0x1p54;
            h = high(x);
        }
        k += (h >> 20) - 1023;
        int i = k >>> 31;
        double y = k + i;
        x = with(x, h & 0x000fffff | 0x3ff - i << 20);
        return y * 3.69423907715893078616e-13 + 4.34294481903251816668e-01 * log(x) + y * 3.01029995663611771306e-01;
    }

    static double log1p(double x) {
        int h = high(x), a = h & 0x7fffffff, k = 1, hu = 1;
        double f = 0, c = 0;
        if (h < 0x3FDA827A) {
            if (a >= 0x3ff00000) return x == -1.0 ? -1.0 / 0.0 : 0.0 / 0.0;
            if (a < 0x3e200000) return a < 0x3c900000 ? x : x - x * x * 0.5;
            if (h > 0 || h <= 0xbfd2bec3) {
                k = 0;
                f = x;
            }
        }
        if (h >= 0x7ff00000) return x + x;
        if (k != 0) {
            double u = h < 0x43400000 ? 1.0 + x : x;
            hu = high(u);
            k = (hu >> 20) - 1023;
            if (h < 0x43400000) c = (k > 0 ? 1.0 - (u - x) : x - (u - 1.0)) / u;
            hu &= 0x000fffff;
            if (hu < 0x6a09e) {
                u = with(u, hu | 0x3ff00000);
            } else {
                k += 1;
                u = with(u, hu | 0x3fe00000);
                hu = 0x00100000 - hu >> 2;
            }
            f = u - 1.0;
        }
        double half = 0.5 * f * f;
        if (hu == 0) {
            if (f == 0) return k == 0 ? 0 : k * LN2_HIGH + (c + k * LN2_LOW);
            double r = half * (1.0 - 0.66666666666666666 * f);
            return k == 0 ? f - r : k * LN2_HIGH - (r - (k * LN2_LOW + c) - f);
        }
        double s = f / (2.0 + f), z = s * s;
        double r = z * (6.666666666666735130e-01 + z * (3.999999999940941908e-01 + z * (2.857142874366239149e-01 + z * (2.222219843214978396e-01 + z * (1.818357216161805012e-01
            + z * (1.531383769920937332e-01 + z * 1.479819860511658591e-01))))));
        return k == 0 ? f - (half - s * (half + r)) : k * LN2_HIGH - (half - (s * (half + r) + (k * LN2_LOW + c)) - f);
    }

    static double sinh(double x) {
        int h = high(x) & 0x7fffffff;
        if (h >= 0x7ff00000) return x;
        double half = x < 0 ? -0.5 : 0.5, a = Mem.abs(x);
        if (h < 0x40360000) {
            if (h < 0x3e300000) return x;
            double t = expm1(a);
            return h < 0x3ff00000 ? half * (2.0 * t - t * t / (t + 1)) : half * (t + t / (t + 1));
        }
        return large(half, a);
    }

    static double cosh(double x) {
        int h = high(x) & 0x7fffffff;
        double a = Mem.abs(x);
        if (h >= 0x7ff00000) return a;
        if (h < 0x3fd62e43) {
            double t = expm1(a), w = 1 + t;
            return h < 0x3c800000 ? w : 1 + t * t / (w + w);
        }
        if (h < 0x40360000) {
            double t = exp(a);
            return 0.5 * t + 0.5 / t;
        }
        return large(0.5, a);
    }

    // half * e^a, also where e^a alone is too large.
    static double large(double half, double a) {
        if (high(a) < 0x40862E42) return half * exp(a);
        if (a > 7.10475860073943863426e+02) return half * (1.0 / 0.0);
        double w = exp(0.5 * a);
        return half * w * w;
    }

    static double tanh(double x) {
        int h = high(x) & 0x7fffffff;
        if (x != x) return x;
        double z = 1;
        if (h < 0x40360000) {
            if (h < 0x3c800000) return x * (1 + x);
            if (h >= 0x3ff00000) {
                z = 1 - 2 / (expm1(2 * Mem.abs(x)) + 2);
            } else {
                double t = expm1(-2 * Mem.abs(x));
                z = -t / (t + 2);
            }
        }
        return x < 0 ? -z : z;
    }

    static double cbrt(double x) {
        int h = high(x), sign = h & 0x80000000;
        h ^= sign;
        if (h >= 0x7ff00000 || x == 0) return x;
        x = Mem.abs(x);
        double t;
        if (h < 0x00100000) {
            t = 0x1p54 * x;
            t = with(t, high(t) / 3 + 696219795);
        } else {
            t = of(h / 3 + 715094163);
        }
        double r = t * t / x, s = 5.42857142857142815906e-01 + r * t;
        t *= 3.57142857142857150787e-01 + 1.60714285714285720630e+00 / (s + 1.41428571428571436819e+00 + -7.05306122448979611050e-01 / s);
        t = of(high(t) + 1);
        s = t * t;
        r = x / s;
        r = (r - t) / (t + t + r);
        t = t + t * r;
        return with(t, high(t) | sign);
    }

    static double hypot(double x, double y) {
        double a = Mem.abs(x), b = Mem.abs(y), scale = 1;
        if (high(b) > high(a)) {
            double t = a;
            a = b;
            b = t;
        }
        int ha = high(a), hb = high(b);
        if (a == 1.0 / 0.0 || b == 1.0 / 0.0) return 1.0 / 0.0;
        if (ha - hb > 0x3c00000) return a + b;
        if (ha > 0x5f300000) {
            if (ha >= 0x7ff00000) return a + b;
            scale = 0x1p600;
        } else if (hb < 0x20b00000) {
            if (b == 0) return a;
            scale = hb <= 0x000fffff ? 0x1p-1022 : 0x1p-600;
        }
        if (scale != 1) {
            a /= scale;
            b /= scale;
            // Fdlibm forgets this for the smallest numbers.
            if (scale != 0x1p-1022) {
                ha = high(a);
                hb = high(b);
            }
        }
        double w = a - b;
        if (w > b) {
            double t1 = of(ha), t2 = a - t1;
            w = Mem.sqrt(t1 * t1 - (b * -b - t2 * (a + t1)));
        } else {
            a = a + a;
            double y1 = of(hb), y2 = b - y1, t1 = of(ha + 0x00100000), t2 = a - t1;
            w = Mem.sqrt(t1 * y1 - (w * -w - (t1 * y2 + t2 * b)));
        }
        return scale * w;
    }

    static double pow(double x, double y) {
        if (y == 0) return 1;
        if (x != x || y != y) return x + y;
        int hx = high(x), hy = high(y), ix = hx & 0x7fffffff, iy = hy & 0x7fffffff;
        double ax = Mem.abs(x), ay = Mem.abs(y);
        // For x < 0: is y odd (1) or even (2)?
        int whole = 0;
        if (hx < 0) whole = ay >= 0x1p53 ? 2 : Mem.floor(ay) != ay ? 0 : 2 - ((int) (long) ay & 1);
        if (ay == 1.0 / 0.0) return ax == 1 ? 0.0 / 0.0 : ax > 1 == hy > 0 ? 1.0 / 0.0 : 0;
        if (ay == 1) return hy < 0 ? 1 / x : x;
        if (y == 2) return x * x;
        if (y == 0.5 && hx >= 0) return Mem.sqrt(x);
        if (ax == 1.0 / 0.0 || ax == 0 || ax == 1) {
            double z = hy < 0 ? 1 / ax : ax;
            if (hx < 0) {
                if (ax == 1 && whole == 0) z = 0.0 / 0.0;
                else if (whole == 1) z = -z;
            }
            return z;
        }
        if (hx < 0 && whole == 0) return 0.0 / 0.0;
        double sign = hx < 0 && whole == 1 ? -1 : 1, t1, t2;
        if (iy > 0x41e00000) {
            if (iy > 0x43f00000 || ix < 0x3fefffff || ix > 0x3ff00000) {
                if (ix <= 0x3fefffff && (ix < 0x3fefffff || iy > 0x43f00000)) return hy < 0 ? sign / 0.0 : sign * 0.0;
                if (ix > 0x3ff00000 || iy > 0x43f00000) return hy > 0 ? sign / 0.0 : sign * 0.0;
            }
            double t = ax - 1, w = t * t * (0.5 - t * (0.3333333333333333333333 - t * 0.25));
            double u = 1.44269502162933349609e+00 * t, v = t * 1.92596299112661746887e-08 - w * 1.44269504088896338700e+00;
            t1 = cut(u + v);
            t2 = v - (t1 - u);
        } else {
            int n = 0;
            if (ix < 0x00100000) {
                ax *= 0x1p53;
                n -= 53;
                ix = high(ax);
            }
            n += (ix >> 20) - 0x3ff;
            int j = ix & 0x000fffff, k = 0;
            ix = j | 0x3ff00000;
            if (j > 0x3988E) {
                if (j < 0xBB67A) {
                    k = 1;
                } else {
                    n += 1;
                    ix -= 0x00100000;
                }
            }
            ax = with(ax, ix);
            double b = k == 0 ? 1.0 : 1.5, u = ax - b, v = 1 / (ax + b), ss = u * v, sh = cut(ss);
            double th = of((ix >> 1 | 0x20000000) + 0x00080000 + (k << 18)), tl = ax - (th - b);
            double sl = v * (u - sh * th - sh * tl), s2 = ss * ss;
            double r = s2 * s2 * (5.99999999999994648725e-01 + s2 * (4.28571428578550184252e-01 + s2 * (3.33333329818377432918e-01 + s2 * (2.72728123808534006489e-01
                + s2 * (2.30660745775561754067e-01 + s2 * 2.06975017800338417784e-01)))));
            r += sl * (sh + ss);
            s2 = sh * sh;
            th = cut(3.0 + s2 + r);
            tl = r - (th - 3.0 - s2);
            u = sh * th;
            v = sl * th + tl * ss;
            double ph = cut(u + v), pl = v - (ph - u), zh = 9.61796700954437255859e-01 * ph;
            double zl = -7.02846165095275826516e-09 * ph + pl * 9.61796693925975554329e-01 + (k == 0 ? 0.0 : 1.35003920212974897128e-08);
            double dh = k == 0 ? 0.0 : 5.84962487220764160156e-01;
            t1 = cut(zh + zl + dh + n);
            t2 = zl - (t1 - n - dh - zh);
        }
        double y1 = cut(y), pl = (y - y1) * t1 + y * t2, ph = y1 * t1, z = pl + ph;
        int j = high(z);
        if (z >= 1024 && (z > 1024 || pl + 8.0085662595372944372e-0017 > z - ph)) return sign / 0.0;
        if ((j & 0x7fffffff) >= 0x4090cc00 && (z < -1075 || pl <= z - ph)) return sign * 0.0;
        int i = j & 0x7fffffff, k = (i >> 20) - 0x3ff, n = 0;
        if (i > 0x3fe00000) {
            n = j + (0x00100000 >> k + 1);
            k = ((n & 0x7fffffff) >> 20) - 0x3ff;
            double t = of(n & ~(0x000fffff >> k));
            n = (n & 0x000fffff | 0x00100000) >> 20 - k;
            if (j < 0) n = -n;
            ph -= t;
        }
        double t = cut(pl + ph), u = t * 6.93147182464599609375e-01;
        double v = (pl - (t - ph)) * 6.93147180559945286227e-01 + t * -1.90465429995776804525e-09;
        z = u + v;
        double w = v - (z - u);
        t = z * z;
        t1 = z - t * p(t);
        double r = z * t1 / (t1 - 2) - (w + z * w);
        z = 1 - (r - z);
        j = high(z) + (n << 20);
        return sign * (j >> 20 <= 0 ? Real.scale(z, n) : with(z, j));
    }

    static double asin(double x) {
        int h = high(x) & 0x7fffffff;
        double a = Mem.abs(x);
        if (h >= 0x3ff00000) return a == 1 ? x * HALF_PI + x * HALF_PI_LOW : 0.0 / 0.0;
        if (h < 0x3fe00000) return h < 0x3e400000 ? x : x + x * ratio(x * x);
        double t = (1 - a) * 0.5, r = ratio(t), s = Mem.sqrt(t);
        if (h >= 0x3FEF3333) {
            t = HALF_PI - (2.0 * (s + s * r) - HALF_PI_LOW);
        } else {
            double w = cut(s), c = (t - w * w) / (s + w);
            double p = 2.0 * s * r - (HALF_PI_LOW - 2.0 * c), q = PI / 4 - 2.0 * w;
            t = PI / 4 - (p - q);
        }
        return x > 0 ? t : -t;
    }

    static double ratio(double t) {
        double p = t * (1.66666666666666657415e-01 + t * (-3.25565818622400915405e-01 + t * (2.01212532134862925881e-01 + t * (-4.00555345006794114027e-02 + t * (7.91534994289814532176e-04 + t * 3.47933107596021167570e-05)))));
        return p / (1 + t * (-2.40339491173441421878e+00 + t * (2.02094576023350569471e+00 + t * (-6.88283971605453293030e-01 + t * 7.70381505559019352791e-02))));
    }

    static double acos(double x) {
        int h = high(x) & 0x7fffffff;
        if (h >= 0x3ff00000) return x == 1 ? 0 : x == -1 ? PI + 2.0 * HALF_PI_LOW : 0.0 / 0.0;
        if (h < 0x3fe00000) return h <= 0x3c600000 ? HALF_PI + HALF_PI_LOW : HALF_PI - (x - (HALF_PI_LOW - x * ratio(x * x)));
        double z = (1 - Mem.abs(x)) * 0.5, s = Mem.sqrt(z), r = ratio(z);
        if (x < 0) return PI - 2.0 * (s + (r * s - HALF_PI_LOW));
        double d = cut(s), c = (z - d * d) / (s + d);
        return 2.0 * (d + (r * s + c));
    }

    static double atan(double x) {
        int h = high(x) & 0x7fffffff;
        boolean minus = x < 0;
        if (x != x) return x;
        if (h >= 0x44100000) return minus ? -HALF_PI - HALF_PI_LOW : HALF_PI + HALF_PI_LOW;
        double up = 0, down = 0, a = Mem.abs(x);
        if (h < 0x3fdc0000) {
            if (h < 0x3e200000) return x;
        } else if (h < 0x3fe60000) {
            up = 4.63647609000806093515e-01;
            down = 2.26987774529616870924e-17;
            x = (2.0 * a - 1) / (2.0 + a);
        } else if (h < 0x3ff30000) {
            up = 7.85398163397448278999e-01;
            down = 3.06161699786838301793e-17;
            x = (a - 1) / (a + 1);
        } else if (h < 0x40038000) {
            up = 9.82793723247329054082e-01;
            down = 1.39033110312309984516e-17;
            x = (a - 1.5) / (1 + 1.5 * a);
        } else {
            up = HALF_PI;
            down = HALF_PI_LOW;
            x = -1.0 / a;
        }
        double z = x * x, w = z * z;
        double s1 = z * (3.33333333333329318027e-01 + w * (1.42857142725034663711e-01 + w * (9.09088713343650656196e-02 + w * (6.66107313738753120669e-02 + w * (4.97687799461593236017e-02 + w * 1.62858201153657823623e-02)))));
        double s2 = w * (-1.99999999998764832476e-01 + w * (-1.11111104054623557880e-01 + w * (-7.69187620504482999495e-02 + w * (-5.83357013379057348645e-02 + w * -3.65315727442169155270e-02))));
        if (h < 0x3fdc0000) return x - x * (s1 + s2);
        z = up - (x * (s1 + s2) - down - x);
        return minus ? -z : z;
    }

    static double atan2(double y, double x) {
        if (x != x || y != y) return x + y;
        int hx = high(x), hy = high(y), ix = hx & 0x7fffffff, iy = hy & 0x7fffffff;
        double z;
        if (x == 1) return atan(y);
        if (y == 0) return hx >= 0 ? y : hy < 0 ? -PI : PI;
        if (x == 0) return hy < 0 ? -HALF_PI : HALF_PI;
        boolean far = iy == 0x7ff00000;
        if (ix == 0x7ff00000) {
            z = far ? hx < 0 ? 3.0 * (PI / 4) : PI / 4 : hx < 0 ? PI : 0;
            return hy < 0 ? -z : z;
        }
        int k = iy - ix >> 20;
        if (far) return hy < 0 ? -HALF_PI : HALF_PI;
        if (k > 60) z = HALF_PI + 0.5 * 1.2246467991473531772E-16;
        else if (hx < 0 && k < -60) z = 0;
        else z = atan(Mem.abs(y / x));
        if (hx < 0) {
            z -= 1.2246467991473531772E-16;
            return hy < 0 ? z - PI : PI - z;
        }
        return hy < 0 ? -z : z;
    }

    static double sin(double x) {
        int n = Angle.reduce(x);
        double a = Angle.high, b = Angle.low;
        double r = (n & 1) == 0 ? sine(a, b) : cosine(a, b);
        return (n & 2) == 0 ? r : -r;
    }

    static double cos(double x) {
        int n = Angle.reduce(x);
        double a = Angle.high, b = Angle.low;
        double r = (n & 1) == 0 ? cosine(a, b) : sine(a, b);
        return (n + 1 & 2) == 0 ? r : -r;
    }

    static double tan(double x) {
        int n = Angle.reduce(x);
        return tangent(Angle.high, Angle.low, (n & 1) != 0);
    }

    // For angles up to a quarter of pi; `y` is what `x` lost.
    static double sine(double x, double y) {
        if ((high(x) & 0x7fffffff) < 0x3e400000) return x;
        double z = x * x, v = z * x;
        double r = 8.33333333332248946124e-03 + z * (-1.98412698298579493134e-04 + z * (2.75573137070700676789e-06 + z * (-2.50507602534068634195e-08 + z * 1.58969099521155010221e-10)));
        if (y == 0) return x + v * (-1.66666666666666324348e-01 + z * r);
        return x - (z * (0.5 * y - v * r) - y - v * -1.66666666666666324348e-01);
    }

    static double cosine(double x, double y) {
        int h = high(x) & 0x7fffffff;
        if (h < 0x3e400000) return 1;
        double z = x * x;
        double r = z * (4.16666666666666019037e-02 + z * (-1.38888888888741095749e-03 + z * (2.48015872894767294178e-05 + z * (-2.75573143513906633035e-07 + z * (2.08757232129817482790e-09 + z * -1.13596475577881948265e-11)))));
        if (h < 0x3FD33333) return 1 - (0.5 * z - (z * r - x * y));
        double q = h > 0x3fe90000 ? 0.28125 : of(h - 0x00200000);
        return 1 - q - (0.5 * z - q - (z * r - x * y));
    }

    // The tangent, or -1 divided by it.
    static double tangent(double x, double y, boolean other) {
        int h = high(x) & 0x7fffffff;
        boolean minus = x < 0, large = h >= 0x3FE59428;
        if (h < 0x3e300000) {
            if (!other) return x;
            return other(x + y, x, y);
        }
        if (large) {
            if (minus) {
                x = -x;
                y = -y;
            }
            x = PI / 4 - x + (3.06161699786838301793e-17 - y);
            y = 0;
        }
        double z = x * x, w = z * z;
        double r = 1.33333333333201242699e-01 + w * (2.18694882948595424599e-02 + w * (3.59207910759131235356e-03 + w * (5.88041240820264096874e-04 + w * (7.81794442939557092300e-05 + w * -1.85586374855275456654e-05))));
        double v = z * (5.39682539762260521377e-02 + w * (8.86323982359930005737e-03 + w * (1.45620945432529025516e-03 + w * (2.46463134818469906812e-04 + w * (7.14072491382608190305e-05 + w * 2.59073051863633712884e-05)))));
        double s = z * x;
        r = y + z * (s * (r + v) + y);
        r += 3.33333333333334091986e-01 * s;
        w = x + r;
        if (large) {
            v = other ? -1 : 1;
            z = v - 2.0 * (x - (w * w / (w + v) - r));
            return minus ? -z : z;
        }
        return other ? other(w, x, r) : w;
    }

    // -1 / (x + r), where w is that sum after rounding.
    static double other(double w, double x, double r) {
        double z = cut(w), v = r - (z - x), a = -1.0 / w, t = cut(a);
        return t + a * (1.0 + t * z + t * v);
    }
}
