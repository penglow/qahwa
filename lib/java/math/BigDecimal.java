package java.math;

public class BigDecimal extends Number implements Comparable<BigDecimal> {
    public static final int ROUND_UP = 0;
    public static final int ROUND_DOWN = 1;
    public static final int ROUND_CEILING = 2;
    public static final int ROUND_FLOOR = 3;
    public static final int ROUND_HALF_UP = 4;
    public static final int ROUND_HALF_DOWN = 5;
    public static final int ROUND_HALF_EVEN = 6;
    public static final int ROUND_UNNECESSARY = 7;

    public static final BigDecimal ZERO = new BigDecimal(BigInteger.ZERO, 0);
    public static final BigDecimal ONE = new BigDecimal(BigInteger.ONE, 0);
    public static final BigDecimal TWO = new BigDecimal(BigInteger.TWO, 0);
    public static final BigDecimal TEN = new BigDecimal(BigInteger.TEN, 0);

    private static final BigInteger[] TEN_POWS = tenPowers();
    private static final BigDecimal[] CACHE = {
        ZERO, ONE, TWO,
        new BigDecimal(BigInteger.valueOf(3), 0),
        new BigDecimal(BigInteger.valueOf(4), 0),
        new BigDecimal(BigInteger.valueOf(5), 0),
        new BigDecimal(BigInteger.valueOf(6), 0),
        new BigDecimal(BigInteger.valueOf(7), 0),
        new BigDecimal(BigInteger.valueOf(8), 0),
        new BigDecimal(BigInteger.valueOf(9), 0),
        TEN
    };

    final BigInteger intVal;
    final int scale;
    private int prec;

    private static BigInteger[] tenPowers() {
        BigInteger[] t = new BigInteger[19];
        t[0] = BigInteger.ONE;
        long v = 1;
        for (int i = 1; i < t.length; i++) {
            v *= 10;
            t[i] = BigInteger.valueOf(v);
        }
        return t;
    }

    static BigInteger tenPow(int n) {
        return n < 19 ? TEN_POWS[n] : BigInteger.TEN.pow(n);
    }

    private static int checkScale(long s) {
        if (s > Integer.MAX_VALUE) Fail.arithmetic("Underflow");
        if (s < Integer.MIN_VALUE) Fail.arithmetic("Overflow");
        return (int) s;
    }

    private int resultScale(long s) {
        if (signum() != 0) return checkScale(s);
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, s));
    }

    private void checkDivisor(BigDecimal divisor) {
        if (divisor.signum() == 0) Fail.arithmetic(signum() == 0 ? "Division undefined" : "Division by zero");
    }

    private static RoundingMode oldMode(int roundingMode) {
        if (roundingMode < 0 || roundingMode > 7) Fail.argument("Invalid rounding mode");
        return RoundingMode.valueOf(roundingMode);
    }

    public BigDecimal(BigInteger unscaledVal, int scale) {
        if (unscaledVal == null) Fail.nothing("Cannot invoke \"Object.getClass()\" because \"val\" is null");
        this.intVal = unscaledVal;
        this.scale = scale;
    }

    public BigDecimal(BigInteger unscaledVal, int scale, MathContext mc) {
        this(doRound(new BigDecimal(unscaledVal, scale), mc));
    }

    private BigDecimal(BigDecimal other) {
        this.intVal = other.intVal;
        this.scale = other.scale;
        this.prec = other.prec;
    }

    public BigDecimal(BigInteger val) {
        this(val, 0);
    }

    public BigDecimal(BigInteger val, MathContext mc) {
        this(doRound(new BigDecimal(val, 0), mc));
    }

    public BigDecimal(int val) {
        this(BigInteger.valueOf(val), 0);
    }

    public BigDecimal(int val, MathContext mc) {
        this(doRound(new BigDecimal(val), mc));
    }

    public BigDecimal(long val) {
        this(BigInteger.valueOf(val), 0);
    }

    public BigDecimal(long val, MathContext mc) {
        this(doRound(new BigDecimal(val), mc));
    }

    public BigDecimal(char[] in) {
        this(in, 0, in.length);
    }

    public BigDecimal(char[] in, MathContext mc) {
        this(in, 0, in.length, mc);
    }

    public BigDecimal(char[] in, int offset, int len) {
        this(parse(in, offset, len));
    }

    public BigDecimal(char[] in, int offset, int len, MathContext mc) {
        this(doRound(parse(in, offset, len), mc));
    }

    public BigDecimal(String val) {
        this(val.toCharArray());
    }

    public BigDecimal(String val, MathContext mc) {
        this(val.toCharArray(), 0, val.length(), mc);
    }

    public BigDecimal(double val) {
        this(fromDouble(val));
    }

    public BigDecimal(double val, MathContext mc) {
        this(doRound(fromDouble(val), mc));
    }

    private static BigDecimal parse(char[] in, int offset, int len) {
        int n = in.length;
        if (offset < 0 || len < 0 || offset > n - len) {
            Fail.raise(new NumberFormatException("Bad offset or len arguments for char[] input."), "");
        }
        if (offset == n) throw new NumberFormatException();
        if (len == 0) Fail.raise(new NumberFormatException("No digits found."), "");
        int end = offset + len;
        int i = offset;
        boolean neg = false;
        char c = in[i];
        if (c == '-' || c == '+') {
            neg = c == '-';
            i++;
        }
        StringBuilder digits = new StringBuilder(len);
        boolean dot = false;
        boolean exp = false;
        int frac = 0;
        for (; i < end; i++) {
            c = in[i];
            if (Character.digit(c, 10) >= 0) {
                digits.append(c);
                if (dot) frac++;
            } else if (c == '.' && !dot) {
                dot = true;
            } else if (c == 'e' || c == 'E') {
                exp = true;
                i++;
                break;
            } else if (c == '.') {
                Fail.raise(new NumberFormatException("Character array contains more than one decimal point."), "");
            } else {
                Fail.raise(new NumberFormatException("Character " + c + " is neither a decimal digit number, decimal point, nor \"e\" notation exponential mark."), "");
            }
        }
        if (digits.length() == 0) Fail.raise(new NumberFormatException("No digits found."), "");
        long scale = frac;
        if (exp) {
            if (i >= end) throw new NumberFormatException();
            boolean eneg = false;
            c = in[i];
            if (c == '-' || c == '+') {
                eneg = c == '-';
                i++;
            }
            if (i >= end) throw new NumberFormatException();
            long ev = 0;
            int sig = 0;
            boolean lead = true;
            for (; i < end; i++) {
                c = in[i];
                int d = Character.digit(c, 10);
                if (d < 0) Fail.raise(new NumberFormatException("Not a digit."), "");
                if (lead && d == 0) continue;
                lead = false;
                if (++sig > 10) Fail.raise(new NumberFormatException("Too many nonzero exponent digits."), "");
                ev = ev * 10 + d;
            }
            if (eneg) ev = -ev;
            scale -= ev;
        }
        if (scale > Integer.MAX_VALUE || scale < Integer.MIN_VALUE) {
            Fail.raise(new NumberFormatException("Exponent overflow."), "");
        }
        BigInteger bi = new BigInteger(digits.toString());
        if (neg && bi.signum() != 0) bi = bi.negate();
        return new BigDecimal(bi, (int) scale);
    }

    private static BigDecimal fromDouble(double val) {
        if (Double.isInfinite(val) || Double.isNaN(val)) Fail.raise(new NumberFormatException("Infinite or NaN"), "");
        long bits = Double.doubleToLongBits(val);
        boolean neg = bits < 0;
        int rawExp = (int) ((bits >>> 52) & 0x7FFL);
        long mant = bits & 0xFFFFFFFFFFFFFL;
        if (rawExp == 0) {
            if (mant == 0) return ZERO;
            rawExp = 1;
        } else {
            mant |= 0x10000000000000L;
        }
        int exp = rawExp - 1075;
        while ((mant & 1L) == 0 && exp < 0) {
            mant >>>= 1;
            exp++;
        }
        BigInteger v = BigInteger.valueOf(neg ? -mant : mant);
        if (exp >= 0) return new BigDecimal(v.shiftLeft(exp), 0);
        return new BigDecimal(v.multiply(BigInteger.valueOf(5).pow(-exp)), -exp);
    }

    public static BigDecimal valueOf(long unscaledVal, int scale) {
        if (scale == 0 && unscaledVal >= 0 && unscaledVal <= 10) return CACHE[(int) unscaledVal];
        return new BigDecimal(BigInteger.valueOf(unscaledVal), scale);
    }

    public static BigDecimal valueOf(long val) {
        return valueOf(val, 0);
    }

    public static BigDecimal valueOf(double val) {
        if (Double.isInfinite(val) || Double.isNaN(val)) Fail.raise(new NumberFormatException("Infinite or NaN"), "");
        return new BigDecimal(Double.toString(val));
    }

    public BigInteger unscaledValue() {
        return intVal;
    }

    public int scale() {
        return scale;
    }

    public int signum() {
        return intVal.signum();
    }

    public int precision() {
        if (prec == 0) {
            if (intVal.signum() == 0) {
                prec = 1;
            } else {
                String s = intVal.toString();
                prec = s.length() - (intVal.signum() < 0 ? 1 : 0);
            }
        }
        return prec;
    }

    public BigDecimal negate() {
        return intVal.signum() == 0 ? this : new BigDecimal(intVal.negate(), scale);
    }

    public BigDecimal negate(MathContext mc) {
        return doRound(negate(), mc);
    }

    public BigDecimal abs() {
        return intVal.signum() < 0 ? negate() : this;
    }

    public BigDecimal abs(MathContext mc) {
        return doRound(abs(), mc);
    }

    public BigDecimal plus() {
        return this;
    }

    public BigDecimal plus(MathContext mc) {
        if (mc.precision == 0) return this;
        return round(mc);
    }

    public BigDecimal round(MathContext mc) {
        return doRound(this, mc);
    }

    private static BigDecimal doRound(BigDecimal d, MathContext mc) {
        if (mc.precision == 0) return d;
        int p = d.precision();
        int drop = p - mc.precision;
        if (drop <= 0) return d;
        BigInteger div = tenPow(drop);
        BigInteger q = divRound(d.intVal, div, mc.roundingMode.oldMode);
        long ns = (long) d.scale - drop;
        BigDecimal res = new BigDecimal(q, checkScale(ns));
        if (res.precision() > mc.precision) {
            return new BigDecimal(divRound(q, BigInteger.TEN, mc.roundingMode.oldMode), checkScale(ns - 1));
        }
        return res;
    }

    private static BigInteger divRound(BigInteger num, BigInteger den, int mode) {
        BigInteger[] qr = num.divideAndRemainder(den);
        BigInteger q = qr[0], r = qr[1];
        if (r.signum() == 0) return q;
        boolean neg = num.signum() < 0;
        int cmp = r.abs().shiftLeft(1).compareTo(den);
        boolean inc;
        switch (mode) {
            case 0: inc = true; break;
            case 1: inc = false; break;
            case 2: inc = !neg; break;
            case 3: inc = neg; break;
            case 4: inc = cmp >= 0; break;
            case 5: inc = cmp > 0; break;
            case 6: inc = cmp > 0 || (cmp == 0 && q.testBit(0)); break;
            case 7:
                Fail.arithmetic("Rounding necessary");
                return q;
            default:
                inc = false;
        }
        return inc ? (neg ? q.subtract(BigInteger.ONE) : q.add(BigInteger.ONE)) : q;
    }

    public BigDecimal add(BigDecimal augend) {
        if (augend == null) Fail.nothing("Cannot read field \"intCompact\" because \"augend\" is null");
        long diff = (long) augend.scale - scale;
        if (diff == 0) return new BigDecimal(intVal.add(augend.intVal), scale);
        if (diff > 0) {
            return new BigDecimal(intVal.multiply(tenPow(checkScale(diff))).add(augend.intVal), augend.scale);
        }
        return new BigDecimal(intVal.add(augend.intVal.multiply(tenPow(checkScale(-diff)))), scale);
    }

    public BigDecimal add(BigDecimal augend, MathContext mc) {
        if (mc.precision == 0) return add(augend);
        augend.signum();
        return doRound(add(augend), mc);
    }

    public BigDecimal subtract(BigDecimal subtrahend) {
        if (subtrahend == null) Fail.nothing("Cannot read field \"intCompact\" because \"subtrahend\" is null");
        return add(subtrahend.negate());
    }

    public BigDecimal subtract(BigDecimal subtrahend, MathContext mc) {
        if (mc.precision == 0) return subtract(subtrahend);
        return add(subtrahend.negate(), mc);
    }

    public BigDecimal multiply(BigDecimal multiplicand) {
        int ns = resultScale((long) scale + multiplicand.scale);
        return new BigDecimal(intVal.multiply(multiplicand.intVal), ns);
    }

    public BigDecimal multiply(BigDecimal multiplicand, MathContext mc) {
        if (mc.precision == 0) return multiply(multiplicand);
        return doRound(multiply(multiplicand), mc);
    }

    public BigDecimal divide(BigDecimal divisor) {
        checkDivisor(divisor);
        int prefScale = resultScale((long) scale - divisor.scale);
        if (signum() == 0) return new BigDecimal(BigInteger.ZERO, prefScale);
        BigInteger u = intVal.abs(), v = divisor.intVal.abs();
        BigInteger g = u.gcd(v);
        u = u.divide(g);
        v = v.divide(g);
        int c2 = 0, c5 = 0;
        while (!v.testBit(0)) {
            v = v.shiftRight(1);
            c2++;
        }
        BigInteger five = BigInteger.valueOf(5);
        while (v.remainder(five).signum() == 0) {
            v = v.divide(five);
            c5++;
        }
        if (!v.equals(BigInteger.ONE)) {
            Fail.arithmetic("Non-terminating decimal expansion; no exact representable decimal result.");
        }
        int extra = Math.max(c2, c5);
        BigInteger mul = BigInteger.TWO.pow(extra - c2).multiply(five.pow(extra - c5));
        BigInteger q = u.multiply(mul);
        if (intVal.signum() != divisor.intVal.signum()) q = q.negate();
        int resScale = checkScale((long) prefScale + extra);
        BigDecimal res = new BigDecimal(q, resScale);
        while (res.scale > prefScale && res.intVal.remainder(BigInteger.TEN).signum() == 0) {
            res = new BigDecimal(res.intVal.divide(BigInteger.TEN), res.scale - 1);
        }
        return res;
    }

    public BigDecimal divide(BigDecimal divisor, RoundingMode roundingMode) {
        return divide(divisor, scale, roundingMode);
    }

    public BigDecimal divide(BigDecimal divisor, int targetScale, RoundingMode roundingMode) {
        int mode = roundingMode.oldMode;
        if (divisor == null) Fail.nothing("Cannot read field \"intCompact\" because \"divisor\" is null");
        if (divisor.signum() == 0) Fail.arithmetic("/ by zero");
        long shift = (long) targetScale + divisor.scale - scale;
        BigInteger num = intVal, den = divisor.intVal;
        if (shift > 0) num = num.multiply(tenPow(checkScale(shift)));
        else if (shift < 0) den = den.multiply(tenPow(checkScale(-shift)));
        if (den.signum() < 0) {
            num = num.negate();
            den = den.negate();
        }
        return new BigDecimal(divRound(num, den, mode), targetScale);
    }

    public BigDecimal divide(BigDecimal divisor, int roundingMode) {
        return divide(divisor, scale, oldMode(roundingMode));
    }

    public BigDecimal divide(BigDecimal divisor, int targetScale, int roundingMode) {
        return divide(divisor, targetScale, oldMode(roundingMode));
    }

    public BigDecimal divide(BigDecimal divisor, MathContext mc) {
        if (mc.precision == 0) return divide(divisor);
        int prefScale = resultScale((long) scale - divisor.scale);
        checkDivisor(divisor);
        if (signum() == 0) return new BigDecimal(BigInteger.ZERO, prefScale);
        int p = mc.precision;
        int extra = p + divisor.precision() - precision();
        BigInteger num = intVal.abs(), den = divisor.intVal.abs();
        BigInteger low = tenPow(p - 1), high = tenPow(p);
        int mode = mc.roundingMode.oldMode;
        BigInteger q;
        boolean exact;
        while (true) {
            BigInteger n = extra > 0 ? num.multiply(tenPow(extra)) : num;
            BigInteger d = extra < 0 ? den.multiply(tenPow(-extra)) : den;
            BigInteger nSigned = intVal.signum() == divisor.intVal.signum() ? n : n.negate();
            exact = nSigned.remainder(d).signum() == 0;
            q = divRound(nSigned, d, mode);
            BigInteger qa = q.abs();
            if (qa.compareTo(high) >= 0) {
                extra--;
            } else if (qa.compareTo(low) < 0 && !exact) {
                extra++;
            } else {
                break;
            }
        }
        int resScale = checkScale((long) prefScale + extra);
        if (exact) {
            while (resScale > prefScale && q.remainder(BigInteger.TEN).signum() == 0) {
                q = q.divide(BigInteger.TEN);
                resScale--;
            }
        }
        return new BigDecimal(q, resScale);
    }

    public BigDecimal divideToIntegralValue(BigDecimal divisor) {
        int prefScale = resultScale((long) scale - divisor.scale);
        checkDivisor(divisor);
        if (abs().compareTo(divisor.abs()) < 0) return new BigDecimal(BigInteger.ZERO, prefScale);
        if (signum() == 0) return new BigDecimal(BigInteger.ZERO, prefScale);
        BigDecimal q = divide(divisor, 0, RoundingMode.DOWN);
        BigInteger v = q.intVal;
        int s = 0;
        if (prefScale > 0) return new BigDecimal(v.multiply(tenPow(prefScale)), prefScale);
        while (s > prefScale && v.remainder(BigInteger.TEN).signum() == 0) {
            v = v.divide(BigInteger.TEN);
            s--;
        }
        return new BigDecimal(v, s);
    }

    public BigDecimal divideToIntegralValue(BigDecimal divisor, MathContext mc) {
        if (mc.precision == 0) return divideToIntegralValue(divisor);
        if (divisor == null) Fail.nothing("Cannot read field \"intCompact\" because \"val\" is null");
        BigDecimal q = divideToIntegralValue(divisor);
        while (q.precision() > mc.precision) {
            if (q.intVal.remainder(BigInteger.TEN).signum() != 0) Fail.arithmetic("Division impossible");
            q = new BigDecimal(q.intVal.divide(BigInteger.TEN), checkScale((long) q.scale - 1));
        }
        return q;
    }

    public BigDecimal remainder(BigDecimal divisor) {
        BigDecimal[] qr = divideAndRemainder(divisor);
        return qr[1];
    }

    public BigDecimal remainder(BigDecimal divisor, MathContext mc) {
        if (mc.precision == 0) return remainder(divisor);
        if (divisor == null) Fail.nothing("Cannot read field \"intCompact\" because \"val\" is null");
        BigDecimal q = divideToIntegralValue(divisor, mc);
        return subtract(q.multiply(divisor));
    }

    public BigDecimal[] divideAndRemainder(BigDecimal divisor) {
        BigDecimal q = divideToIntegralValue(divisor);
        BigDecimal r = subtract(q.multiply(divisor));
        return new BigDecimal[] { q, r };
    }

    public BigDecimal[] divideAndRemainder(BigDecimal divisor, MathContext mc) {
        if (mc.precision == 0) return divideAndRemainder(divisor);
        if (divisor == null) Fail.nothing("Cannot read field \"intCompact\" because \"val\" is null");
        BigDecimal q = divideToIntegralValue(divisor, mc);
        return new BigDecimal[] { q, subtract(q.multiply(divisor)) };
    }

    public BigDecimal sqrt(MathContext mc) {
        RoundingMode mode = mc.roundingMode;
        if (signum() < 0) Fail.arithmetic("Attempted square root of negative BigDecimal");
        int p = mc.precision;
        int pref = scale / 2;
        if (signum() == 0) return new BigDecimal(BigInteger.ZERO, pref);
        int q0 = scale >= 0 ? (scale + 1) / 2 : scale / 2;
        int e0 = (int) ((long) q0 * 2 - scale);
        if (p == 0) {
            BigInteger n = intVal.abs().multiply(tenPow(e0));
            BigInteger s = n.sqrt();
            if (!s.multiply(s).equals(n)) Fail.arithmetic("Computed square root not exact.");
            if (q0 != pref) s = s.divide(BigInteger.TEN);
            return new BigDecimal(s, pref);
        }
        long d = (long) precision() - 1 - scale;
        long e = d >= 0 ? d / 2 : (d - 1) / 2;
        long ql = (long) p - 1 - e;
        if (ql > Integer.MAX_VALUE || ql < Integer.MIN_VALUE) Fail.arithmetic(ql > 0 ? "Underflow" : "Overflow");
        int q = (int) ql;
        int qc = q > q0 ? q : q0;
        int ex = (int) ((long) qc * 2 - scale);
        BigInteger n = intVal.abs().multiply(tenPow(ex));
        BigInteger s = n.sqrt();
        BigInteger rem = n.subtract(s.multiply(s));
        if (rem.signum() == 0) {
            BigInteger u = s;
            if (qc != pref) u = u.divide(tenPow(qc - pref));
            BigDecimal r = new BigDecimal(u, pref);
            while (r.precision() > p && r.intVal.remainder(BigInteger.TEN).signum() == 0) {
                r = new BigDecimal(r.intVal.divide(BigInteger.TEN), checkScale((long) r.scale - 1));
            }
            if (r.precision() <= p) return r;
            if (mode == RoundingMode.UNNECESSARY) Fail.arithmetic("Computed square root not exact.");
            return doRound(r, mc);
        }
        if (mode == RoundingMode.UNNECESSARY) Fail.arithmetic("Computed square root not exact.");
        BigInteger base;
        boolean inc;
        if (qc == q) {
            base = s;
            inc = rem.compareTo(s) > 0;
        } else {
            BigInteger div = tenPow(qc - q);
            BigInteger[] qr = s.divideAndRemainder(div);
            base = qr[0];
            inc = qr[1].compareTo(div.shiftRight(1)) >= 0;
        }
        int om = mode.oldMode;
        if (om == 0 || om == 2) inc = true;
        else if (om == 1 || om == 3) inc = false;
        if (inc) base = base.add(BigInteger.ONE);
        BigDecimal r = new BigDecimal(base, q);
        // Drop trailing zeros toward the preferred scale, and while the result has more digits than asked.
        while ((r.scale > pref || r.precision() > p) && r.intVal.remainder(BigInteger.TEN).signum() == 0) {
            r = new BigDecimal(r.intVal.divide(BigInteger.TEN), r.scale - 1);
        }
        return r;
    }

    public BigDecimal pow(int n) {
        if (n < 0 || n > 999999999) Fail.arithmetic("Invalid operation");
        return new BigDecimal(intVal.pow(n), resultScale((long) scale * n));
    }

    public BigDecimal pow(int n, MathContext mc) {
        if (mc.precision == 0) return pow(n);
        if (n < -999999999 || n > 999999999) Fail.arithmetic("Invalid operation");
        int an = n < 0 ? -n : n;
        int elength = 1;
        for (int t = an; t >= 10; t /= 10) elength++;
        if (elength > mc.precision) Fail.arithmetic("Invalid operation");
        if (n == 0) return ONE;
        boolean inv = n < 0;
        MathContext work = new MathContext(mc.precision + elength + 1, mc.getRoundingMode());
        BigDecimal res = ONE;
        int bits = 32 - Integer.numberOfLeadingZeros(an);
        for (int i = bits - 1; i >= 0; i--) {
            res = res.multiply(res, work);
            if (((an >>> i) & 1) != 0) res = res.multiply(this, work);
        }
        if (inv) res = ONE.divide(res, work);
        return doRound(res, mc);
    }

    public BigDecimal setScale(int newScale) {
        return setScale(newScale, RoundingMode.UNNECESSARY);
    }

    public BigDecimal setScale(int newScale, RoundingMode roundingMode) {
        int mode = roundingMode.oldMode;
        if (newScale == scale) return this;
        if (signum() == 0) return new BigDecimal(BigInteger.ZERO, newScale);
        long diff = (long) newScale - scale;
        if (diff > 0) return new BigDecimal(intVal.multiply(tenPow(checkScale(diff))), newScale);
        return new BigDecimal(divRound(intVal, tenPow(checkScale(-diff)), mode), newScale);
    }

    public BigDecimal setScale(int newScale, int roundingMode) {
        return setScale(newScale, oldMode(roundingMode));
    }

    public BigDecimal stripTrailingZeros() {
        if (signum() == 0) return ZERO;
        BigInteger v = intVal;
        int s = scale;
        while (v.remainder(BigInteger.TEN).signum() == 0) {
            v = v.divide(BigInteger.TEN);
            s = checkScale((long) s - 1);
        }
        return new BigDecimal(v, s);
    }

    public BigDecimal movePointLeft(int n) {
        int ns = resultScale((long) scale + n);
        BigDecimal num = new BigDecimal(intVal, ns);
        return ns < 0 ? num.setScale(0, RoundingMode.UNNECESSARY) : num;
    }

    public BigDecimal movePointRight(int n) {
        int ns = resultScale((long) scale - n);
        BigDecimal num = new BigDecimal(intVal, ns);
        return ns < 0 ? num.setScale(0, RoundingMode.UNNECESSARY) : num;
    }

    public BigDecimal scaleByPowerOfTen(int n) {
        return new BigDecimal(intVal, resultScale((long) scale - n));
    }

    public int compareTo(BigDecimal val) {
        int vs = val.scale;
        int s1 = signum(), s2 = val.signum();
        if (s1 != s2) return s1 < s2 ? -1 : 1;
        if (s1 == 0) return 0;
        if (scale == vs) return intVal.compareTo(val.intVal);
        long adj1 = (long) precision() - 1 - scale;
        long adj2 = (long) val.precision() - 1 - vs;
        if (adj1 != adj2) return (adj1 < adj2 ? -1 : 1) * s1;
        if (scale < vs) {
            return intVal.multiply(tenPow(vs - scale)).compareTo(val.intVal);
        } else {
            return intVal.compareTo(val.intVal.multiply(tenPow(scale - vs)));
        }
    }

    public boolean equals(Object x) {
        if (!(x instanceof BigDecimal)) return false;
        BigDecimal o = (BigDecimal) x;
        return scale == o.scale && intVal.equals(o.intVal);
    }

    public int hashCode() {
        return 31 * intVal.hashCode() + scale;
    }

    public BigDecimal min(BigDecimal val) {
        return compareTo(val) <= 0 ? this : val;
    }

    public BigDecimal max(BigDecimal val) {
        return compareTo(val) >= 0 ? this : val;
    }

    public String toPlainString() {
        String s = intVal.abs().toString();
        String sign = signum() < 0 ? "-" : "";
        if (scale == 0) return sign + s;
        if (scale < 0) {
            if (signum() == 0) return "0";
            StringBuilder sb = new StringBuilder(sign.length() + s.length() - scale);
            sb.append(sign).append(s);
            for (int i = 0; i < -scale; i++) sb.append('0');
            return sb.toString();
        }
        int dot = s.length() - scale;
        StringBuilder sb = new StringBuilder(sign.length() + s.length() + Math.max(0, -dot) + 2);
        sb.append(sign);
        if (dot <= 0) {
            sb.append("0.");
            for (int i = 0; i < -dot; i++) sb.append('0');
            sb.append(s);
        } else {
            sb.append(s, 0, dot).append('.').append(s, dot, s.length());
        }
        return sb.toString();
    }

    public String toString() {
        String s = intVal.abs().toString();
        long adj = (long) s.length() - 1 - scale;
        if (scale >= 0 && adj >= -6) return toPlainString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        if (signum() < 0) sb.append('-');
        sb.append(s.charAt(0));
        if (s.length() > 1) sb.append('.').append(s, 1, s.length());
        if (adj != 0) sb.append('E').append(adj > 0 ? "+" : "").append(adj);
        return sb.toString();
    }

    public String toEngineeringString() {
        String s = intVal.abs().toString();
        long adj = (long) s.length() - 1 - scale;
        if (scale >= 0 && adj >= -6) return toPlainString();
        int sig = (int) (adj % 3);
        if (sig < 0) sig += 3;
        int lead = 1 + sig;
        if (signum() == 0) {
            if (sig != 0) {
                int pad = 3 - sig;
                adj += pad;
                if (adj != 0) return "0." + (pad == 2 ? "00" : "0") + "E" + (adj > 0 ? "+" : "") + adj;
            }
            return toString();
        }
        adj -= sig;
        StringBuilder sb = new StringBuilder(s.length() + 16);
        if (signum() < 0) sb.append('-');
        if (lead >= s.length()) {
            sb.append(s);
            for (int i = s.length(); i < lead; i++) sb.append('0');
        } else {
            sb.append(s, 0, lead).append('.').append(s, lead, s.length());
        }
        if (adj != 0) sb.append('E').append(adj > 0 ? "+" : "").append(adj);
        return sb.toString();
    }

    public BigInteger toBigInteger() {
        return setScale(0, RoundingMode.DOWN).intVal;
    }

    public BigInteger toBigIntegerExact() {
        return setScale(0, RoundingMode.UNNECESSARY).intVal;
    }

    public int intValue() {
        return toBigInteger().intValue();
    }

    public long longValue() {
        return toBigInteger().longValue();
    }

    private BigInteger exactInteger(int digits, BigInteger min, BigInteger max) {
        if (signum() == 0) return BigInteger.ZERO;
        if (scale > 0) {
            if ((long) precision() - scale > 19) Fail.arithmetic("Overflow");
            BigDecimal s = stripTrailingZeros();
            if (s.scale > 0) Fail.arithmetic("Rounding necessary");
            return s.withinRange(digits, min, max);
        }
        return withinRange(digits, min, max);
    }

    private BigInteger withinRange(int digits, BigInteger min, BigInteger max) {
        if ((long) precision() - scale > digits) Fail.arithmetic("Overflow");
        BigInteger v = scale == 0 ? intVal : intVal.multiply(tenPow(-scale));
        if (v.compareTo(min) < 0 || v.compareTo(max) > 0) Fail.arithmetic("Overflow");
        return v;
    }

    public int intValueExact() {
        return exactInteger(10, BigInteger.valueOf(Integer.MIN_VALUE), BigInteger.valueOf(Integer.MAX_VALUE)).intValue();
    }

    public long longValueExact() {
        return exactInteger(19, BigInteger.valueOf(Long.MIN_VALUE), BigInteger.valueOf(Long.MAX_VALUE)).longValue();
    }

    public short shortValueExact() {
        return (short) exactInteger(5, BigInteger.valueOf(Short.MIN_VALUE), BigInteger.valueOf(Short.MAX_VALUE)).intValue();
    }

    public byte byteValueExact() {
        return (byte) exactInteger(3, BigInteger.valueOf(Byte.MIN_VALUE), BigInteger.valueOf(Byte.MAX_VALUE)).intValue();
    }

    public float floatValue() {
        return Float.parseFloat(toString());
    }

    public double doubleValue() {
        return Double.parseDouble(toString());
    }

    public BigDecimal ulp() {
        return valueOf(1, scale);
    }
}
