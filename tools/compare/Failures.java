/** Calls of the library that fail. The argument is the number of the case. */
class Failures {
    static class HugeInStart {
        static {
            new StringBuilder().setLength(2147483647);
        }

        static void start() {
        }
    }

    static String nothing() {
        return null;
    }

    static Object nothing(int n) {
        return new Object();
    }

    public static void main(String[] args) {
        String s = "abc", w = "\u0400bc", no = nothing();
        StringBuilder b = new StringBuilder("abc"), nob = no == null ? null : b;
        CharSequence nocs = no;
        char[] ca = { 'a', 'b', 'c' }, noca = no == null ? null : ca;
        int[] ia = { 1, 2 };
        byte[] noba = no == null ? null : new byte[1];
        Object o = s, noo = no;
        switch (Integer.parseInt(args[0])) {
            case 0 -> s.charAt(3);
            case 1 -> w.charAt(-1);
            case 2 -> s.codePointAt(3);
            case 3 -> s.subSequence(2, 9);
            case 4 -> s.substring(4);
            case 5 -> s.substring(-1);
            case 6 -> s.substring(2, 1);
            case 7 -> w.substring(0, 4);
            case 8 -> s.repeat(-1);
            case 9 -> s.getChars(0, 5, ca, 0);
            case 10 -> s.getChars(0, 3, ca, 1);
            case 11 -> s.getChars(0, 1, noca, 0);
            case 12 -> new String(ca, 1, 5);
            case 13 -> new String(noca);
            case 14 -> String.valueOf(noca);
            case 15 -> String.valueOf(ca, 2, 2);
            case 16 -> String.copyValueOf(ca, 2, 2);
            case 17 -> new String(no);
            case 18 -> new String(nob);
            case 19 -> new String(new int[1], 0, 2);
            case 20 -> new String(new int[] { -1 }, 0, 1);
            case 21 -> s.concat(no);
            case 22 -> s.compareTo(no);
            case 23 -> s.compareToIgnoreCase(no);
            case 24 -> s.contains(no);
            case 25 -> s.contentEquals(nocs);
            case 26 -> s.endsWith(no);
            case 27 -> s.startsWith(no);
            case 28 -> s.startsWith(no, 1);
            case 29 -> s.lastIndexOf(no);
            case 30 -> s.lastIndexOf(no, 1);
            case 31 -> String.join(no, "a");
            case 32 -> String.join("a", (CharSequence[]) noo);
            case 33 -> s.regionMatches(0, no, 0, 1);
            case 34 -> s.regionMatches(true, 0, no, 0, 1);
            case 35 -> s.replace(no, "a");
            case 36 -> s.replace("a", no);
            case 37 -> s.split(no);
            case 38 -> s.indexOf(no);
            case 39 -> s.indexOf(no, 1);
            case 40 -> s.indexOf("a", 2, 1);
            case 41 -> s.indexOf('a', 2, 1);
            case 42 -> s.indexOf(no, 0, 1);
            case 43 -> new String(noba);
            case 44 -> new String(new byte[2], 1, 4);
            case 45 -> b.charAt(3);
            case 46 -> b.codePointAt(3);
            case 47 -> b.setCharAt(3, 'a');
            case 48 -> b.delete(4, 9);
            case 49 -> b.delete(2, 1);
            case 50 -> b.deleteCharAt(3);
            case 51 -> b.insert(4, "a");
            case 52 -> b.insert(4, o);
            case 53 -> b.insert(4, nocs);
            case 54 -> b.insert(4, new StringBuilder("q"));
            case 55 -> b.insert(4, "abc", 1, 2);
            case 56 -> b.insert(1, "abc", 2, 1);
            case 57 -> b.insert(4, true);
            case 58 -> b.insert(4, 'a');
            case 59 -> b.insert(4, 1);
            case 60 -> b.insert(4, 1L);
            case 61 -> b.insert(4, 1.0);
            case 62 -> b.insert(4, 1f);
            case 63 -> b.insert(4, ca);
            case 64 -> b.insert(1, noca);
            case 65 -> b.insert(4, ca, 0, 1);
            case 66 -> b.insert(1, ca, 2, 5);
            case 67 -> b.replace(4, 5, "a");
            case 68 -> b.replace(1, 2, no);
            case 69 -> b.subSequence(2, 1);
            case 70 -> b.append(noca);
            case 71 -> b.append(ca, 2, 5);
            case 72 -> b.append("abc", 2, 5);
            case 73 -> new StringBuilder(no);
            case 74 -> new StringBuilder(nocs);
            case 75 -> new StringBuilder(-1);
            case 76 -> b.lastIndexOf(no);
            case 77 -> b.getChars(0, 5, ca, 0);
            case 78 -> b.repeat("a", -1);
            case 79 -> b.repeat('a', -1);
            case 80 -> b.repeat(-7, 1);
            case 81 -> b.appendCodePoint(-1);
            case 82 -> b.compareTo(nob);
            case 83 -> b.setLength(-1);
            case 84 -> b.substring(4);
            case 85 -> b.substring(2, 1);
            case 86 -> b.indexOf(no);
            case 87 -> Integer.parseInt("12a");
            case 88 -> Integer.parseInt(no);
            case 89 -> Integer.parseInt("");
            case 90 -> Integer.parseInt("9999999999");
            case 91 -> Integer.parseInt("-");
            case 92 -> Integer.parseInt("12", 1);
            case 93 -> Integer.parseInt("12", 99);
            case 94 -> Integer.parseInt("12", 2);
            case 95 -> Integer.parseInt("12", 0, 3, 10);
            case 96 -> Integer.parseInt("a12x", 1, 4, 10);
            case 97 -> Integer.parseInt("12", 1, 1, 10);
            case 98 -> Integer.parseInt(no, 0, 1, 10);
            case 99 -> Long.parseLong("12L");
            case 100 -> Long.parseLong(no);
            case 101 -> Long.parseLong("");
            case 102 -> Long.parseLong("99999999999999999999");
            case 103 -> Long.parseLong("12", 1);
            case 104 -> Long.parseLong("12", 99);
            case 105 -> Long.parseLong("1L", 10);
            case 106 -> Double.parseDouble("a");
            case 107 -> Double.parseDouble(no);
            case 108 -> Double.parseDouble(" ");
            case 109 -> Double.parseDouble("1x");
            case 110 -> Double.parseDouble("0x1");
            case 111 -> Double.parseDouble("1..2");
            case 112 -> Double.parseDouble("1e");
            case 113 -> Double.parseDouble("Nan");
            case 114 -> Double.parseDouble("-Inf");
            case 115 -> Double.parseDouble("9".repeat(1200) + "x");
            case 116 -> Character.toString(-1);
            case 117 -> Math.addExact(Integer.MAX_VALUE, 1);
            case 118 -> Math.addExact(Long.MAX_VALUE, 1L);
            case 119 -> Math.subtractExact(Integer.MIN_VALUE, 1);
            case 120 -> Math.subtractExact(Long.MIN_VALUE, 1L);
            case 121 -> Math.multiplyExact(Integer.MIN_VALUE, 2);
            case 122 -> Math.multiplyExact(Long.MIN_VALUE, 2);
            case 123 -> Math.multiplyExact(Long.MIN_VALUE, -1L);
            case 124 -> Math.incrementExact(Integer.MAX_VALUE);
            case 125 -> Math.incrementExact(Long.MAX_VALUE);
            case 126 -> Math.decrementExact(Integer.MIN_VALUE);
            case 127 -> Math.decrementExact(Long.MIN_VALUE);
            case 128 -> Math.negateExact(Integer.MIN_VALUE);
            case 129 -> Math.negateExact(Long.MIN_VALUE);
            case 130 -> Math.absExact(Integer.MIN_VALUE);
            case 131 -> Math.absExact(Long.MIN_VALUE);
            case 132 -> Math.toIntExact(1L << 40);
            case 133 -> Math.clamp(1, 3, 2);
            case 134 -> Math.clamp(1L, 3L, 2L);
            case 135 -> Math.clamp(1.0, 3.0, 2.0);
            case 136 -> Math.clamp(1.0, 0.0 / 0, 2.0);
            case 137 -> Math.clamp(1f, 3f, 2f);
            case 138 -> Math.clamp(1.0, 0.0, -0.0);
            case 139 -> Math.floorDiv(1, ia[0] - 1);
            case 140 -> Math.floorMod(1L, 0L);
            case 141 -> Math.ceilDiv(1L, 0);
            case 142 -> Math.divideExact(Integer.MIN_VALUE, -1);
            case 143 -> Integer.divideUnsigned(1, 0);
            case 144 -> Long.remainderUnsigned(1, 0);
            case 145 -> System.arraycopy(null, 0, ca, 0, 1);
            case 146 -> System.arraycopy(ia, 0, ca, 0, 1);
            case 147 -> System.arraycopy("a", 0, ca, 0, 1);
            case 148 -> System.arraycopy(ca, 0, "a", 0, 1);
            case 149 -> System.arraycopy(ca, -1, ca, 0, 1);
            case 150 -> System.arraycopy(ca, 1, ca, -1, 1);
            case 151 -> System.arraycopy(ca, 1, ca, 1, -1);
            case 152 -> System.arraycopy(ca, 1, ca, 0, 3);
            case 153 -> System.arraycopy(ca, 0, new char[2], 1, 2);
            case 154 -> System.arraycopy(new Object[] { "a", b }, 0, new String[2], 0, 2);
            case 155 -> System.arraycopy(new Object[] { "a", b }, 0, new String[2], 0, 3);
            case 156 -> System.arraycopy(new Object[] { "a", b }, 0, ia, 0, 2);
            case 157 -> System.arraycopy(ia, 0, new Object[2], 0, 1);
            case 158 -> System.arraycopy(new Object[] { ia, b }, 0, new int[2][], 0, 2);
            case 159 -> System.out.println(noca);
            case 160 -> s.toUpperCase().substring(1).charAt(2);
            case 161 -> no.strip();
            case 162 -> nob.append(1);
            case 163 -> b.append(1).append("x").charAt(9);
            case 164 -> b.setLength(2147483647);
            case 165 -> HugeInStart.start();
            case 166 -> s.repeat(2000000000);
            case 167 -> "".repeat(2000000000).charAt(0);
            case 168 -> System.out.println(new int[2147483647].length);
            case 169 -> System.out.println(new char[2147483646][5].length);
            case 170 -> w.repeat(1).repeat(715827883);
            case 171 -> Counting.run(0, new int[7], new int[3]);
            case 172 -> Counting.run(1, new int[7], new int[3]);
            case 173 -> Counting.run(2, new int[7], new int[3]);
            case 174 -> Counting.run(3, new int[7], new int[3]);
            case 175 -> Counting.run(4, new int[7], new int[3]);
            case 176 -> Counting.run(5, new int[7], new int[3]);
            case 177 -> Counting.run(6, new int[7], new int[3]);
            case 178 -> Counting.run(7, new int[7], new int[3]);
            case 179 -> Counting.run(8, new int[7], new int[3]);
            case 180 -> Counting.run(9, new int[7], new int[3]);
            case 181 -> Counting.run(10, new int[7], new int[3]);
            case 182 -> Counting.run(11, new int[7], new int[3]);
            case 183 -> Counting.run(12, new int[7], new int[3]);
            case 184 -> Counting.run(13, new int[7], new int[3]);
            case 185 -> Counting.run(14, new int[7], new int[3]);
            case 186 -> Counting.run(15, new int[7], new int[3]);
            case 187 -> Counting.run(16, new int[7], new int[3]);
            case 188 -> Counting.run(17, new int[7], new int[3]);
            case 189 -> Counting.run(18, new int[7], new int[3]);
            case 190 -> Counting.run(19, new int[7], new int[3]);
            case 191 -> Texts.run(0);
            case 192 -> Texts.run(1);
            case 193 -> Texts.run(2);
            case 194 -> Texts.run(3);
            case 195 -> Texts.run(4);
            case 196 -> Texts.run(5);
            case 197 -> Texts.run(6);
            case 198 -> Texts.run(7);
            case 199 -> Texts.run(8);
            case 200 -> Texts.run(9);
            case 201 -> Texts.run(10);
            case 202 -> Texts.run(11);
            case 203 -> Texts.run(12);
            case 204 -> Texts.run(13);
            case 205 -> Texts.run(14);
            case 206 -> Texts.run(15);
            case 207 -> Texts.run(16);
            case 208 -> Texts.run(17);
            case 209 -> Texts.run(18);
            case 210 -> Texts.run(19);
            case 211 -> Counting.run(20, new int[0], new int[0]);
            case 212 -> Counting.run(21, new int[0], new int[0]);
            case 213 -> System.out.println(Below.text.length());
            case 214 -> System.out.println((X) nothing(1));
            case 215 -> System.out.println(new int[2147483647][-1].length);
            case 216 -> System.out.println(new int[0][2147483647][-3].length);
            case 217 -> System.out.println(new int[0][2147483647].length / 0);
            case 218 -> b.repeat(-1, 0).repeat(-1, 1);
            case 219 -> Integer.parseInt(nocs == null ? "12x" : s, 1, 3, 10);
            case 220 -> Long.parseLong(b, 0, 2, 10);
            case 221 -> b.repeat(nocs, 2).repeat(s, -1);
            case 222 -> System.out.println(((Late) null).LIMIT / 0);
            case 223 -> Below.other.length();
            case 224 -> System.out.println(Below.deeper.next.length);
            case 225 -> System.out.println(new int[3][2147483647][-1].length);
            case 226 -> System.out.println(new int[3][0][-1].length);
            case 227 -> new Lowest().run(0);
            case 228 -> new Lowest().run(1);
            case 229 -> Inner.Below.text.length();
            case 230 -> Lowest.get().length();
            case 231 -> Below.get().length();
            case 232 -> new Lowest().get(1).length();
            default -> System.out.println("no such case");
        }
    }
}

/** Loops that look as if their counter always fits the array. */
class Counting {
    static int[] own = new int[2];

    static void run(int which, int[] a, int[] b) {
        int n = a.length;
        int moved = a.length;
        int[] c = b;
        c = a;
        switch (which) {
            case 0 -> {
                for (int i = 0; i < n; i++) b[i] = i;
            }
            case 1 -> {
                for (int i = 0; i < a.length; i++) {
                    i += 2;
                    a[i] = i;
                }
            }
            case 2 -> {
                for (int i = -1; i < n; i++) a[i] = i;
            }
            case 3 -> {
                for (int i = 0; i < a.length; i--) a[i] = i;
            }
            case 4 -> {
                for (int i = 0; i <= n; i++) a[i] = i;
            }
            case 5 -> {
                for (int i = 0; i < a.length; i++) {
                    a = b;
                    a[i + 1] = a[i];
                }
            }
            case 6 -> {
                c = b;
                for (int i = 0; i < n; i++) c[i]++;
            }
            case 7 -> {
                moved += 5;
                for (int i = 0; i < moved; i++) c[i] += i;
            }
            case 8 -> {
                for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) System.out.print(c[j] + c[i] + b[j]);
            }
            case 9 -> {
                for (int i = 0, k = n - 9; i < n; i++, k++) System.out.print(c[i] + c[k]);
            }
            case 10 -> {
                for (int i = 0; i < n || i < 99; i++) c[i] = i;
            }
            case 11 -> {
                for (int i = 0; i < own.length; i++) {
                    own = new int[1];
                    own[i] = 1;
                }
            }
            case 12 -> {
                int[] d = b;
                int m = d.length;
                for (int i = 0; i < m; i++) {
                    for (int j = 0; j < m; j++) d[j] = i;
                    for (int j = i; j < m + 1; j++) d[j] = i;
                }
            }
            case 13 -> {
                int[] d = b;
                int m = d.length;
                for (int i = 0; i < m; i += Integer.MAX_VALUE) d[i] = i;
            }
            case 14 -> {
                int[] none = which > 0 ? null : c;
                if (n < 0) System.out.println(none.length);
                System.out.println(none[0]);
            }
            case 15 -> {
                int[] none = which > 0 ? null : c;
                for (int i = 0; i < n; i++) if (c[i] > 5 && none.length > 3 || i > 1) System.out.println(none[i]);
            }
            case 16 -> {
                int[] d = b;
                for (int i = 0; i < d.length && (i = i + 4) > 0; i++) d[i] = i;
            }
            case 17 -> {
                int[] d = b;
                for (int i = 0; i < d.length; i++) for (int j = i - 1; j < d.length; j++) d[j] = i;
            }
            case 18 -> {
                int[] d = b, e = c;
                for (int i = 0; i < e.length; i++) for (int j = i + 1; j < d.length; j++) e[j] = d[i + j];
            }
            case 19 -> {
                int[] d = b;
                for (int i = 0, k = (i = -5); i < d.length; i++) d[i] = k;
            }
            case 20 -> {
                int m = a.length;
                ++m;
                for (int i = 0; i < m; i++) a[i] = 1;
            }
            case 21 -> {
                for (int i = 0, j = --i; i < a.length; i++) a[i] = j;
            }
            default -> System.out.println("no such loop");
        }
    }
}

/** The hidden variables of a `switch` on a string. */
class Texts {
    static void run(int w) {
      String no = null; int k;
      switch (w) {
      case 0: switch (no) {} break;
      case 1: switch (no) { default: } break;
      case 2: switch (no) { default: break; case "a": } break;
      case 3: k = switch (no) { default -> 1; }; break;
      case 4: switch ("") { case "": int z = 1; switch (no) { case "b": } } break;
      case 5: switch ("") { case "": int z = switch (no) { case "b" -> 1; default -> 2; }; } break;
      case 6: int j = switch ("") { case "": int z = switch (no) { case "b" -> 1; default -> 2; }; yield 3; default: yield 4; }; break;
      case 7: int l = 5 + switch ("") { case "": int z = switch (no) { case "b" -> 1; default -> 2; }; yield 3; default: yield 4; }; break;
      case 8: switch ("") { default: switch (no) { case "b": } } break;
      case 9: switch ("") { case "": case "c": } switch (no) { case "b": } break;
      case 10: switch (""){ case "": switch ("") { case "": switch (no) { case "b": } } } break;
      case 11: switch (""){ case "": int[] q = null; for (int y : q) ; } break;
      case 12: k = switch (no) { default: yield 1; }; break;
      case 13: k = switch (""){ default: switch (no) { case "b": } yield 1; }; break;
      case 14: int r = 5 + switch (no) { case "b" -> 1; default -> 2; }; break;
      case 15: k = switch ("") { case "" -> switch (no) { case "b" -> 1; default -> 2; }; default -> 2; }; break;
      case 16: k = 3 * switch (w) { case 16 -> switch (no) { case "b" -> 1; default -> 2; }; default -> 2; }; break;
      case 17: switch (no) { case "b": case "c": } break;
      case 18: System.out.println(switch (no) { case "b" -> 1; default -> 2; }); break;
      case 19: System.out.println(switch (w) { case 1: yield 3; default: switch (no) { case "b": } yield 2; }); break;
      }
    }
}

/** Static fields named through a class below theirs. */
class Above {
    static String text;
    static final String other = Failures.nothing();
    static Above deeper;
    int[] next;
}

class Below extends Above {
    static String get() {
        return text;
    }
    String get(int i) {
        return null;
    }
}

class Lowest extends Below {
    void run(int w) {
        if (w == 0) super.text.length();
        super.get(1).length();
    }
}

class Inner {
    static class Below extends Above {
    }
}

class X {
}

class Late {
    static final int LIMIT = 7;
    static {
        System.err.println("not started");
    }
}
