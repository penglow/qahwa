package qahwa;

class Format {
    static final int LEFT = 1, ALT = 2, PLUS = 4, SPACE = 8, ZERO = 16, GROUP = 32, PAREN = 64, REL = 128, DATE = 256;
    static final String FLAGS = "-#+ 0,(<";
    static final String DATES = "ABCDFHILMNQRSTYZabcdehjklmprsyz";
    static int point;

    static class Spec {
        int from, to, index, flags, width = -1, precision = -1;
        char conv;
        boolean upper;
    }

    static void format(StringBuilder out, String f, Object[] args) {
        if (f == null) Fail.nothing("Cannot invoke \"String.length()\" because \"s\" is null");
        ArrayList<Spec> list = parse(f);
        int ordinary = 1, last = 0;
        for (int k = 0; k < list.size(); k++) {
            Spec s = list.get(k);
            if (s.conv == 0) {
                out.append(f, s.from, s.to);
                continue;
            }
            if (s.conv == 'n') {
                out.append('\n');
                continue;
            }
            if (s.conv == '%') {
                pad(out, "%", s.width, s.flags, false);
                continue;
            }
            int idx;
            if ((s.flags & REL) != 0) {
                if (last == 0) throw new MissingFormatArgumentException(spec(s));
                idx = last;
            } else if (s.index != 0) {
                idx = s.index;
                last = idx;
            } else {
                idx = ordinary++;
                last = idx;
            }
            if (idx < 1 || args != null && idx > args.length) throw new MissingFormatArgumentException(spec(s));
            write(out, s, args == null ? null : args[idx - 1]);
        }
    }

    static ArrayList<Spec> parse(String f) {
        ArrayList<Spec> list = new ArrayList<Spec>();
        int n = f.length(), i = 0, text = 0;
        while (i < n) {
            if (f.charAt(i) != '%') {
                i++;
                continue;
            }
            if (text < i) addText(list, f, text, i);
            int start = i;
            int p = i + 1;
            if (p >= n) throw new UnknownFormatConversionException("%");
            int q = p;
            while (q < n && digit(f.charAt(q))) q++;
            Spec s = new Spec();
            if (q > p && q < n && f.charAt(q) == '$') {
                int idx = num(f, p, q);
                if (idx == 0) throw new IllegalFormatArgumentIndexException(0);
                if (idx < 0) throw new IllegalFormatArgumentIndexException(-1);
                s.index = idx;
                p = q + 1;
            }
            int fl = 0;
            char dup = 0;
            while (p < n) {
                char c = f.charAt(p);
                int bit = flagBit(c);
                if (bit == 0) break;
                if ((fl & bit) != 0) dup = c;
                else fl |= bit;
                p++;
            }
            s.flags = fl;
            if (p < n && digit(f.charAt(p))) {
                q = p;
                while (q < n && digit(f.charAt(q))) q++;
                s.width = num(f, p, q);
                if (s.width < -1) throw new IllegalFormatWidthException(s.width);
                p = q;
            }
            if (p < n && f.charAt(p) == '.') {
                q = p + 1;
                if (q >= n || !digit(f.charAt(q))) throw unknownStart(f, start);
                while (q < n && digit(f.charAt(q))) q++;
                s.precision = num(f, p + 1, q);
                if (s.precision < -1) throw new IllegalFormatPrecisionException(s.precision);
                p = q;
            }
            if (p >= n) throw unknownStart(f, start);
            if (dup != 0) throw new DuplicateFormatFlagsException(String.valueOf(dup));
            char c = f.charAt(p++);
            if (!letter(c) && c != '%') throw unknownStart(f, start);
            if (c == 't' || c == 'T') {
                if (p >= n) throw new UnknownFormatConversionException(String.valueOf(c));
                char d = f.charAt(p);
                if (DATES.indexOf(d) >= 0) {
                    s.conv = d;
                    s.flags |= DATE;
                    s.upper = c == 'T';
                    p++;
                } else if (letter(d) || d == '%') {
                    throw new UnknownFormatConversionException("t" + d);
                } else {
                    throw new UnknownFormatConversionException(String.valueOf(c));
                }
            } else {
                if (c >= 'A' && c <= 'Z') {
                    if ("XEGASCBH".indexOf(c) < 0) {
                        throw new UnknownFormatConversionException(String.valueOf(c));
                    }
                    s.conv = (char) (c + 32);
                    s.upper = true;
                } else {
                    if ("dxofegascbhn%".indexOf(c) < 0) {
                        throw new UnknownFormatConversionException(String.valueOf(c));
                    }
                    s.conv = c;
                }
            }
            validate(s);
            list.add(s);
            i = p;
            text = p;
        }
        if (text < n) addText(list, f, text, n);
        return list;
    }

    static void addText(ArrayList<Spec> list, String f, int from, int to) {
        Spec s = new Spec();
        s.from = from;
        s.to = to;
        list.add(s);
    }

    static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }

    static boolean letter(char c) {
        return c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z';
    }

    static int flagBit(char c) {
        int i = FLAGS.indexOf(c);
        return i < 0 ? 0 : 1 << i;
    }

    static int num(String f, int from, int to) {
        int x = 0;
        for (int i = from; i < to; i++) {
            int d = f.charAt(i) - '0';
            if (x > 214748364 || x == 214748364 && d > 7) return Integer.MIN_VALUE;
            x = x * 10 + d;
        }
        return x;
    }

    static UnknownFormatConversionException unknownStart(String f, int start) {
        return new UnknownFormatConversionException(start + 1 < f.length() ? String.valueOf(f.charAt(start + 1)) : "%");
    }

    static String flagString(int flags) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < FLAGS.length(); i++) if ((flags & 1 << i) != 0) b.append(FLAGS.charAt(i));
        return b.toString();
    }

    static String spec(Spec s) {
        StringBuilder b = new StringBuilder("%");
        b.append(flagString(s.flags));
        if ((s.flags & REL) == 0 && s.index != 0) b.append(s.index).append('$');
        if (s.width != -1) b.append(s.width);
        if (s.precision != -1) b.append('.').append(s.precision);
        if ((s.flags & DATE) != 0) b.append(s.upper ? 'T' : 't').append(s.conv);
        else b.append(s.upper ? Character.toUpperCase(s.conv) : s.conv);
        return b.toString();
    }

    static void validate(Spec s) {
        int fl = s.flags, f7 = fl & 127;
        char c = s.conv;
        if (c == 'n') {
            if (s.precision != -1) throw new IllegalFormatPrecisionException(s.precision);
            if (s.width != -1) throw new IllegalFormatWidthException(s.width);
            if (fl != 0) throw new IllegalFormatFlagsException(flagString(fl));
            return;
        }
        if (c == '%') {
            if (s.precision != -1) throw new IllegalFormatPrecisionException(s.precision);
            if ((fl & ~LEFT) != 0) throw new IllegalFormatFlagsException(flagString(fl));
            if ((fl & LEFT) != 0 && s.width == -1) throw new MissingFormatWidthException(spec(s));
            return;
        }
        boolean date = (fl & DATE) != 0;
        if (!date && c == 'c') {
            if (s.precision != -1) throw new IllegalFormatPrecisionException(s.precision);
            mismatch(f7 & ~LEFT, c);
        }
        if (!date && (c == 'b' || c == 'h')) mismatch(f7 & ALT, c);
        if (s.width == -1 && (fl & LEFT) != 0) throw new MissingFormatWidthException(spec(s));
        boolean numeric = !date && (c == 'd' || c == 'x' || c == 'o' || c == 'f' || c == 'e' || c == 'g' || c == 'a');
        if (s.width == -1 && (fl & ZERO) != 0 && numeric) throw new MissingFormatWidthException(spec(s));
        if ((numeric || date) && ((fl & LEFT) != 0 && (fl & ZERO) != 0 || (fl & PLUS) != 0 && (fl & SPACE) != 0)) {
            String all = flagString(fl);
            if (s.upper && !date) all = (fl & LEFT) != 0 ? "-^" + all.substring(1) : "^" + all;
            throw new IllegalFormatFlagsException(all);
        }
        if (s.precision != -1 && (date || c == 'd' || c == 'x' || c == 'o')) throw new IllegalFormatPrecisionException(s.precision);
        int bad = 0;
        if (date || c == 'b' || c == 'h') bad = f7 & ~LEFT;
        else if (c == 's') bad = f7 & (PLUS | SPACE | ZERO | GROUP | PAREN);
        else if (c == 'd') bad = f7 & ALT;
        else if (c == 'x' || c == 'o' || c == 'e') bad = f7 & GROUP;
        else if (c == 'g') bad = f7 & ALT;
        else if (c == 'a') bad = f7 & (GROUP | PAREN);
        mismatch(bad, c);
    }

    static void mismatch(int bad, char c) {
        if (bad != 0) throw new FormatFlagsConversionMismatchException(flagString(bad), c);
    }

    static void write(StringBuilder out, Spec s, Object a) {
        char c = s.conv;
        if ((s.flags & DATE) != 0) {
            if (a == null) str(out, "null", s);
            else if (a instanceof Long) Fail.later("dates in format");
            else throw new IllegalFormatConversionException(c, a.getClass());
            return;
        }
        if (c == 's' && (s.flags & ALT) != 0) throw new FormatFlagsConversionMismatchException("#", 's');
        if (c == 'b') {
            boolean v = a != null && (!(a instanceof Boolean) || ((Boolean) a).booleanValue());
            str(out, v ? "true" : "false", s);
            return;
        }
        if (a == null) {
            str(out, "null", s);
            return;
        }
        if (c == 's') {
            str(out, a.toString(), s);
        } else if (c == 'h') {
            str(out, Integer.toHexString(a.hashCode()), s);
        } else if (c == 'c') {
            String v;
            if (a instanceof Character) {
                v = Text.of(((Character) a).charValue());
            } else if (a instanceof Byte || a instanceof Short || a instanceof Integer) {
                int cp = ((Number) a).intValue();
                if (cp < 0 || cp > 0x10FFFF) throw new IllegalFormatCodePointException(cp);
                StringBuilder b = new StringBuilder();
                b.appendCodePoint(cp);
                v = b.toString();
            } else {
                throw new IllegalFormatConversionException(c, a.getClass());
            }
            str(out, v, s);
        } else if (c == 'd' || c == 'x' || c == 'o') {
            if (a instanceof BigInteger) {
                writeBigInteger(out, s, (BigInteger) a);
                return;
            }
            if (!(a instanceof Byte || a instanceof Short || a instanceof Integer || a instanceof Long)) {
                throw new IllegalFormatConversionException(c, a.getClass());
            }
            if (c == 'd') {
                long v = ((Number) a).longValue();
                boolean neg = v < 0;
                String digits = Long.toString(v);
                if (neg) digits = digits.substring(1);
                pad(out, build(digits, "", "", neg, s.width, s.flags), s.width, s.flags, false);
            } else {
                int bad = (s.flags & 127) & (PLUS | SPACE | PAREN);
                if (bad != 0) throw new FormatFlagsConversionMismatchException(flagString(bad), c);
                String digits;
                if (a instanceof Byte) {
                    int v = ((Byte) a).intValue();
                    if (v < 0) v &= 255;
                    digits = c == 'x' ? Integer.toHexString(v) : Integer.toOctalString(v);
                } else if (a instanceof Short) {
                    int v = ((Short) a).intValue();
                    if (v < 0) v &= 65535;
                    digits = c == 'x' ? Integer.toHexString(v) : Integer.toOctalString(v);
                } else if (a instanceof Integer) {
                    int v = ((Integer) a).intValue();
                    digits = c == 'x' ? Integer.toHexString(v) : Integer.toOctalString(v);
                } else {
                    long v = ((Long) a).longValue();
                    digits = c == 'x' ? Long.toHexString(v) : Long.toOctalString(v);
                }
                String prefix = (s.flags & ALT) == 0 ? "" : c == 'o' ? "0" : "0x";
                pad(out, build(digits, "", prefix, false, s.width, s.flags), s.width, s.flags, s.upper);
            }
        } else if (a instanceof BigDecimal && (c == 'f' || c == 'e' || c == 'g')) {
            writeBigDecimal(out, s, (BigDecimal) a);
        } else {
            if (!(a instanceof Double) && !(a instanceof Float)) throw new IllegalFormatConversionException(c, a.getClass());
            double v = a instanceof Float ? (double) ((Float) a).floatValue() : ((Double) a).doubleValue();
            writeFloat(out, s, v);
        }
    }

    static void writeBigInteger(StringBuilder out, Spec s, BigInteger v) {
        boolean neg = v.signum() < 0;
        BigInteger mag = neg ? v.negate() : v;
        if (s.conv == 'd') {
            pad(out, build(mag.toString(), "", "", neg, s.width, s.flags), s.width, s.flags, false);
            return;
        }
        String digits = mag.toString(s.conv == 'x' ? 16 : 8);
        String prefix = (s.flags & ALT) == 0 ? "" : s.conv == 'o' ? "0" : s.upper ? "0X" : "0x";
        pad(out, build(digits, "", prefix, neg, s.width, s.flags), s.width, s.flags, s.upper);
    }

    static void writeBigDecimal(StringBuilder out, Spec s, BigDecimal v) {
        boolean neg = v.signum() < 0;
        BigDecimal a = neg ? v.negate() : v;
        StringBuilder d = new StringBuilder();
        if (a.signum() == 0) {
            d.append('0');
            point = 1;
        } else {
            String u = a.unscaledValue().toString();
            d.append(u);
            point = u.length() - a.scale();
            int lead = 0;
            while (lead < d.length() && d.charAt(lead) == '0') lead++;
            if (lead > 0) {
                d.delete(0, lead);
                point -= lead;
            }
        }
        if (s.conv == 'f') {
            int prec = s.precision == -1 ? 6 : s.precision;
            round(d, point + prec);
            fixed(out, s, d, prec, (s.flags & ALT) != 0, neg);
        } else if (s.conv == 'e') {
            int prec = s.precision == -1 ? 6 : s.precision;
            int exp = a.signum() == 0 ? -a.scale() : point - 1;
            if (a.signum() != 0) round(d, prec + 1);
            else while (d.length() < prec + 1) d.append('0');
            if (a.signum() != 0) exp = point - 1;
            exp(out, s, d, prec, (s.flags & ALT) != 0, exp, neg);
        } else {
            int sig = s.precision == -1 ? 6 : s.precision;
            if (sig == 0) sig = 1;
            if (a.signum() != 0) round(d, sig);
            int e = a.signum() == 0 ? -a.scale() : point - 1;
            if (a.signum() == 0) {
                if (a.scale() == 0) {
                    fixed(out, s, d, sig - 1, false, neg);
                } else {
                    while (d.length() < sig) d.append('0');
                    exp(out, s, d, sig - 1, false, e, neg);
                }
            } else if (e >= -4 && e < sig) {
                fixed(out, s, d, sig - e - 1, false, neg);
            } else {
                exp(out, s, d, sig - 1, false, e, neg);
            }
        }
    }

    static void str(StringBuilder out, String v, Spec s) {
        if (s.precision != -1 && v != null && v.length() > s.precision) v = v.substring(0, s.precision);
        if (v == null && s.upper) Fail.nothing("Cannot invoke \"String.toUpperCase(java.util.Locale)\" because \"s\" is null");
        pad(out, v == null ? "null" : v, s.width, s.flags, s.upper);
    }

    static void pad(StringBuilder out, String s, int width, int flags, boolean upper) {
        if (upper) s = s.toUpperCase();
        int n = s.length(), gap = width - n;
        if (gap > 0 && (flags & LEFT) == 0) spaces(out, gap);
        out.append(s);
        if (gap > 0 && (flags & LEFT) != 0) spaces(out, gap);
    }

    static void spaces(StringBuilder out, int n) {
        for (int i = 0; i < n; i++) out.append(' ');
    }

    static String build(String digits, String tail, String prefix, boolean neg, int width, int flags) {
        if ((flags & GROUP) != 0) digits = group(digits);
        String open = "", close = "";
        if (neg) {
            if ((flags & PAREN) != 0) {
                open = "(";
                close = ")";
            } else {
                open = "-";
            }
        } else if ((flags & PLUS) != 0) {
            open = "+";
        } else if ((flags & SPACE) != 0) {
            open = " ";
        }
        int len = open.length() + prefix.length() + digits.length() + tail.length() + close.length();
        if ((flags & ZERO) != 0 && width > len) {
            StringBuilder b = new StringBuilder(open);
            b.append(prefix);
            for (int i = len; i < width; i++) b.append('0');
            b.append(digits).append(tail).append(close);
            return b.toString();
        }
        return open + prefix + digits + tail + close;
    }

    static String group(String d) {
        int n = d.length();
        if (n <= 3) return d;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) b.append(',');
            b.append(d.charAt(i));
        }
        return b.toString();
    }

    static void special(StringBuilder out, Spec s, boolean neg, String word) {
        String v = word;
        if (neg) {
            if ((s.flags & PAREN) != 0) v = "(" + word + ")";
            else v = "-" + word;
        } else if (word.length() > 3) {
            if ((s.flags & PLUS) != 0) v = "+" + word;
            else if ((s.flags & SPACE) != 0) v = " " + word;
        }
        pad(out, v, s.width, s.flags, s.upper);
    }

    static void writeFloat(StringBuilder out, Spec s, double v) {
        if (v != v) {
            special(out, s, false, "NaN");
            return;
        }
        if (v == Double.POSITIVE_INFINITY || v == Double.NEGATIVE_INFINITY) {
            special(out, s, v < 0, "Infinity");
            return;
        }
        long bits = Mem.bits(v);
        boolean neg = bits < 0;
        double abs = neg ? -v : v;
        if (s.conv == 'a') {
            hex(out, s, bits & 0x7FFFFFFFFFFFFFFFL, neg);
            return;
        }
        StringBuilder d = new StringBuilder();
        if (abs == 0.0) {
            d.append('0');
            point = 1;
        } else {
            decimal(abs, d);
        }
        if (s.conv == 'f') {
            int prec = s.precision == -1 ? 6 : s.precision;
            round(d, point + prec);
            fixed(out, s, d, prec, (s.flags & ALT) != 0, neg);
        } else if (s.conv == 'e') {
            int prec = s.precision == -1 ? 6 : s.precision;
            round(d, prec + 1);
            exp(out, s, d, prec, (s.flags & ALT) != 0, point - 1, neg);
        } else {
            int sig = s.precision == -1 ? 6 : s.precision;
            if (sig == 0) sig = 1;
            round(d, sig);
            int e = point - 1;
            if (e >= -4 && e < sig) fixed(out, s, d, sig - e - 1, false, neg);
            else exp(out, s, d, sig - 1, false, e, neg);
        }
    }

    static void decimal(double x, StringBuilder d) {
        String s = Text.of(x);
        int e = 0, n = s.length();
        int at = s.indexOf('E');
        if (at >= 0) {
            e = Integer.parseInt(s.substring(at + 1));
            n = at;
        }
        int before = 0;
        boolean dot = false;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == '.') dot = true;
            else {
                d.append(c);
                if (!dot) before++;
            }
        }
        point = before + e;
        int lead = 0;
        while (lead < d.length() && d.charAt(lead) == '0') lead++;
        if (lead > 0) {
            d.delete(0, lead);
            point -= lead;
        }
    }

    static void round(StringBuilder d, int count) {
        if (count <= 0) {
            if (count == 0 && d.length() > 0 && d.charAt(0) >= '5') {
                d.setLength(0);
                d.append('1');
                point++;
            } else {
                d.setLength(0);
                d.append('0');
                point = 1;
            }
            return;
        }
        if (d.length() <= count) {
            while (d.length() < count) d.append('0');
            return;
        }
        boolean up = d.charAt(count) >= '5';
        d.setLength(count);
        if (!up) return;
        int i = count - 1;
        while (i >= 0 && d.charAt(i) == '9') {
            d.setCharAt(i, '0');
            i--;
        }
        if (i < 0) {
            d.insert(0, '1');
            point++;
        } else {
            d.setCharAt(i, (char) (d.charAt(i) + 1));
        }
    }

    static void fixed(StringBuilder out, Spec s, StringBuilder d, int prec, boolean alt, boolean neg) {
        int dot = point;
        String ip;
        if (dot <= 0) {
            ip = "0";
        } else if (dot >= d.length()) {
            StringBuilder b = new StringBuilder(d);
            while (b.length() < dot) b.append('0');
            ip = b.toString();
        } else {
            ip = d.substring(0, dot);
        }
        StringBuilder f = new StringBuilder();
        if (dot < 0) {
            for (int i = 0; i < -dot && f.length() < prec; i++) f.append('0');
            for (int i = 0; i < d.length() && f.length() < prec; i++) f.append(d.charAt(i));
        } else {
            for (int i = dot; i < d.length() && f.length() < prec; i++) f.append(d.charAt(i));
        }
        while (f.length() < prec) f.append('0');
        String tail = prec > 0 || alt ? "." + f.toString() : "";
        pad(out, build(ip, tail, "", neg, s.width, s.flags), s.width, s.flags, s.upper);
    }

    static void exp(StringBuilder out, Spec s, StringBuilder d, int prec, boolean alt, int e, boolean neg) {
        StringBuilder f = new StringBuilder();
        if (prec > 0 || alt) {
            f.append('.');
            for (int i = 1; i <= prec; i++) f.append(i < d.length() ? d.charAt(i) : '0');
        }
        f.append('e').append(e < 0 ? '-' : '+');
        int a = e < 0 ? -e : e;
        if (a < 10) f.append('0');
        f.append(a);
        pad(out, build(Text.of(d.charAt(0)), f.toString(), "", neg, s.width, s.flags), s.width, s.flags, s.upper);
    }

    static void hex(StringBuilder out, Spec s, long bits, boolean neg) {
        int ex = (int) (bits >>> 52);
        long f = bits & 0xFFFFFFFFFFFFFL;
        boolean zero = ex == 0 && f == 0;
        String lead, digits, tail;
        int p = s.precision;
        if (p < 0) {
            if (zero) {
                lead = "0";
                digits = "0";
                tail = "p0";
            } else if (ex == 0) {
                lead = "0";
                digits = trim(hexDigits(f));
                tail = "p-1022";
            } else {
                lead = "1";
                digits = trim(hexDigits(f));
                tail = "p" + Text.of(ex - 1023);
            }
        } else {
            if (p < 1) p = 1;
            int e;
            if (zero) {
                lead = "0";
                e = 0;
                digits = zeros(p);
            } else if (ex == 0 && s.precision >= 13) {
                lead = "0";
                e = -1022;
                digits = hexDigits(f) + zeros(p - 13);
            } else {
                lead = "1";
                long frac;
                if (ex == 0) {
                    int h = 63 - Long.numberOfLeadingZeros(f);
                    frac = (f - (1L << h)) << (52 - h);
                    e = h - 1074;
                } else {
                    frac = f;
                    e = ex - 1023;
                }
                if (p >= 13) {
                    digits = hexDigits(frac) + zeros(p - 13);
                } else {
                    int[] ds = new int[13];
                    for (int i = 0; i < 13; i++) ds[i] = (int) (frac >>> (48 - 4 * i)) & 15;
                    int next = ds[p];
                    boolean sticky = false;
                    for (int i = p + 1; i < 13; i++) if (ds[i] != 0) sticky = true;
                    boolean up = next > 8 || next == 8 && (sticky || (ds[p - 1] & 1) != 0);
                    if (up) {
                        int i = p - 1;
                        while (i >= 0 && ds[i] == 15) {
                            ds[i] = 0;
                            i--;
                        }
                        if (i < 0) e++;
                        else ds[i]++;
                    }
                    StringBuilder b = new StringBuilder();
                    for (int i = 0; i < p; i++) b.append(Character.forDigit(ds[i], 16));
                    digits = b.toString();
                }
            }
            tail = "p" + Text.of(e);
        }
        int sign = neg || (s.flags & (PLUS | SPACE)) != 0 ? 1 : 0;
        int len = sign + 4 + digits.length() + tail.length();
        int base = sign + 4 + trim(digits).length() + tail.length();
        int w = (s.flags & ZERO) != 0 && s.width > base ? len + s.width - base : s.width;
        pad(out, build(lead, "." + digits + tail, "0x", neg, w, s.flags), s.width, s.flags, s.upper);
    }

    static String hexDigits(long f) {
        StringBuilder b = new StringBuilder();
        for (int i = 12; i >= 0; i--) b.append(Character.forDigit((int) (f >>> (4 * i)) & 15, 16));
        return b.toString();
    }

    static String trim(String s) {
        int n = s.length();
        while (n > 1 && s.charAt(n - 1) == '0') n--;
        return s.substring(0, n);
    }

    static String zeros(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append('0');
        return b.toString();
    }
}
