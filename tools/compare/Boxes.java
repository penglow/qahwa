/** Boxes that are null where a number is needed, for what the JVM says about each place. The argument is the number of the case. */
class Boxes {
    Integer count;
    Boxes next;
    static Integer shared;
    static Boxes one = new Boxes();
    static Integer[] cells = { null, null };
    static Boolean flag;
    static final int ONE = 1;

    static Integer none() {
        return null;
    }

    static Boxes self() {
        return one;
    }

    static int plain(int x) {
        return x;
    }

    static int many(int... x) {
        return x.length;
    }

    static int back(Integer x) {
        return x;
    }

    static long wide(Integer x) {
        return x;
    }

    void own() {
        count++;
    }

    void ownAdd() {
        count += 2;
    }

    void ownThis() {
        this.count++;
    }

    int ownRead() {
        return count;
    }

    int ownNext() {
        return next.count;
    }

    static void inFor(Integer[] all) {
        long sum = 0;
        for (int x : all) sum += x;
    }

    static void inFor(Integer from, long until) {
        for (Integer i = from; i < until; i++) shared = i;
    }

    public static void main(String[] args) {
        Integer x = null;
        final Integer fixed = null;
        Boxes b = one, nob = one.next;
        final Boxes held = one;
        Integer[] a = { null, null }, noa = null;
        final Integer[] ha = a;
        Object o = null;
        Boolean no = null;
        int i = 1;
        final int j = 1;
        int[] ints = { 1, 2 };
        long[] longs = { 1, 2 };
        int y;
        double d;
        switch (Integer.parseInt(args[0])) {
            case 0 -> y = x;
            case 1 -> d = x;
            case 2 -> y = fixed;
            case 3 -> y = b.count;
            case 4 -> y = a[0];
            case 5 -> y = a[i];
            case 6 -> y = none();
            case 7 -> y = (int) o;
            case 8 -> y = (Integer) o;
            case 9 -> y = -x;
            case 10 -> y = +x;
            case 11 -> y = ~x;
            case 12 -> y = x + 1;
            case 13 -> y = 1 + x;
            case 14 -> y = x + x;
            case 15 -> y = 1 + (2 + x);
            case 16 -> x++;
            case 17 -> ++x;
            case 18 -> x += 1;
            case 19 -> y = x++;
            case 20 -> y = ++x;
            case 21 -> x += x;
            case 22 -> b.count++;
            case 23 -> ++b.count;
            case 24 -> b.count += 1;
            case 25 -> y = b.count++;
            case 26 -> held.count++;
            case 27 -> self().count++;
            case 28 -> a[0]++;
            case 29 -> a[i]++;
            case 30 -> a[j]++;
            case 31 -> ha[i] += 5;
            case 32 -> ha[j]--;
            case 33 -> a[i + 0]++;
            case 34 -> cells[i]++;
            case 35 -> shared++;
            case 36 -> Boxes.shared++;
            case 37 -> one.shared += 1;
            case 38 -> new Boxes().own();
            case 39 -> new Boxes().ownAdd();
            case 40 -> new Boxes().ownThis();
            case 41 -> new Boxes().ownRead();
            case 42 -> new Boxes().ownNext();
            case 43 -> nob.count++;
            case 44 -> noa[0]++;
            case 45 -> noa[i] += 1;
            case 46 -> a[5]++;
            case 47 -> inFor(a);
            case 48 -> inFor(null, 5);
            case 49 -> { for (int q : a) y = q; }
            case 50 -> { for (double q : new Integer[] { null }) d = q; }
            case 51 -> { if (no) y = 1; }
            case 52 -> { if (!no) y = 1; }
            case 53 -> { if (i == 1 && no) y = 1; }
            case 54 -> { while (no) y = 1; }
            case 55 -> y = no ? 1 : 2;
            case 56 -> { boolean q = no; }
            case 57 -> { boolean q = i == 1 && no; }
            case 58 -> { boolean q = no | true; }
            case 59 -> { boolean q = no == true; }
            case 60 -> { boolean q = x == 1; }
            case 61 -> { boolean q = x < 1; }
            case 62 -> { switch (x) { case 1 -> y = 1; default -> y = 2; } }
            case 63 -> y = switch (x) { case 1 -> 1; default -> 2; };
            case 64 -> plain(x);
            case 65 -> many(1, x);
            case 66 -> back(x);
            case 67 -> wide(x);
            case 68 -> y = ints[x];
            case 69 -> ints[x] = 1;
            case 70 -> ints[x]++;
            case 71 -> ints[i] = x;
            case 72 -> ints[i] += x;
            case 73 -> longs[i] = x;
            case 74 -> longs[i] <<= x;
            case 75 -> y = new int[x].length;
            case 76 -> y = new int[1][x].length;
            case 77 -> y = new int[] { 1, x }.length;
            case 78 -> y = i == 1 ? x : 2;
            case 79 -> y = i == 1 ? null : 2;
            case 80 -> x = i == 1 ? x : 2;
            case 81 -> y = switch (i) { case 1 -> x; default -> 2; };
            case 82 -> y = 1 + switch (i) { case 1 -> x; default -> 2; };
            case 83 -> x.intValue();
            case 84 -> x.compareTo(1);
            case 85 -> Integer.valueOf(1).compareTo(x);
            case 86 -> Integer.valueOf(1).compareTo(null);
            case 87 -> Double.valueOf(1).compareTo(null);
            case 88 -> Character.valueOf('a').compareTo(null);
            case 89 -> Boolean.TRUE.compareTo(null);
            case 90 -> Integer.valueOf("a");
            case 91 -> Integer.valueOf("a", 10);
            case 92 -> Integer.valueOf(null);
            case 93 -> new Integer("a");
            case 94 -> Long.valueOf("a");
            case 95 -> Long.valueOf("a", 10);
            case 96 -> new Long("a");
            case 97 -> Double.valueOf("a");
            case 98 -> new Double("a");
            case 99 -> Short.valueOf("a");
            case 100 -> Short.valueOf("40000");
            case 101 -> Short.parseShort("40000", 10);
            case 102 -> Byte.valueOf("a");
            case 103 -> Byte.valueOf("200");
            case 104 -> Byte.parseByte("-129", 10);
            case 105 -> Float.valueOf("a");
            case 106 -> Float.parseFloat("");
            case 107 -> Float.parseFloat(null);
            case 108 -> new Short("70000");
            case 109 -> new Byte("a");
            case 110 -> new Float("a");
            case 111 -> y = (int) (Object) "s";
            case 112 -> y = (int) (Object) 1L;
            case 113 -> no = (Boolean) (Object) 1;
            case 114 -> { Object[] q = new Integer[1]; q[0] = 1L; }
            case 115 -> { Object[] q = new Integer[1]; q[0] = "s"; }
            case 116 -> x.toString();
            case 117 -> x.equals(1);
            case 118 -> y = (x);
            case 119 -> y = 1 / Integer.valueOf(0);
            case 120 -> { Integer q = 1; q /= 0; }
            case 121 -> { Integer q = 1; q %= fixed; }
            case 122 -> b.next.count = 1;
            case 123 -> { Integer q = b.next.count; }
            case 124 -> y = b.next.count;
            case 125 -> y = self().count;
            case 126 -> (i == 1 ? b : held).count++;
            case 127 -> new Boxes().count++;
            case 128 -> self().next.count++;
            case 129 -> b.next.count++;
            case 130 -> a[plain(1)]++;
            case 131 -> { byte q = 1; a[q]++; }
            case 132 -> d = longs[1] + x;
            case 133 -> { String q = "" + (int) x; }
            case 134 -> { long q = 5; q += x; }
            case 135 -> { long q = 5; q *= none(); }
            case 136 -> { int q = 5; q += none() + x; }
            case 137 -> i += no ? 1 : 2;
            case 138 -> y = Math.max(x, 1);
            case 139 -> y = (int) (long) x;
            case 140 -> x--;
            case 141 -> { Character q = null; q++; }
            case 142 -> { Character q = null; y = q; }
            case 143 -> { Double q = null; d = q; }
            case 144 -> { Long q = null; d = q; }
            case 145 -> { Byte q = null; d = q; }
            case 146 -> { Short q = null; d = q; }
            case 147 -> { Float q = null; d = q; }
            case 148 -> y = a[Integer.valueOf(0)];
            case 149 -> { Integer q = 1; y = a[q]; }
            case 150 -> { Integer q = 1; y = a[(int) q]; }
            case 151 -> { Character q = 1; y = a[+q]; }
            case 152 -> { Object q = 1; y = a[(int) q]; }
            case 153 -> { Integer q = 1; a[q]++; }
            case 154 -> { Integer q = 1; Integer[][] w = new Integer[2][2]; y = w[1][q]; }
            case 155 -> { Long q = 1L; y = a[(int) (long) q]; }
            case 156 -> y =
                    1 +
                    x;
            case 157 -> y =
                    x
                    + 1;
            case 158 -> {
                for (int q
                    :
                    a)
                    y = q;
            }
            case 159 -> y = many(1,
                    2,
                    x);
            case 160 -> i
                    +=
                    x;
            case 161 -> x
                    +=
                    1;
            case 162 -> a
                    [i]
                    ++;
            case 163 -> b
                    .count
                    -= 1;
            case 164 -> y = i == 1 ?
                    x :
                    2;
            case 165 -> y = (
                    x);
            case 166 -> y = (int)
                    o;
            case 167 -> {
                if (i == 1 &&
                    no)
                    y = 1;
            }
            case 168 -> ints[5] =
                    Integer.valueOf(3);
            case 169 -> {
                Object[] q = new String[1];
                q[0] =
                    5;
            }
            case 170 -> {
                Integer q = 1;
                q /=
                    0;
            }
            case 171 -> {
                switch (
                    x) {
                    default -> y = 1;
                }
            }
            case 172 -> y = none(
                    )
                    + 1;
            case 173 -> y = ints[
                    x];
            case 174 -> y = -
                    x;
            case 175 -> y = Integer.valueOf(5)
                    / (i -
                    Integer.valueOf(1));
            case 176 -> { boolean q = (no
                    == true); }
            case 177 -> y = (int) (Object)
                    "s";
            case 178 -> { if
                    (
                    no
                    ) i++; }
            case 179 -> { while
                    (
                    no
                    ) i++; }
            case 180 -> { do i++; while
                    (
                    no
                    ); }
            case 181 -> { for (;
                    no
                    ;) i++; }
            case 182 -> { switch
                    (
                    a[0]
                    ) { case 1: i++; } }
            case 183 -> i = switch
                    (
                    a[0]
                    ) { case 1 -> 1; default -> 2; };
            case 184 -> { if
                    (
                    (no)
                    ) i++; }
            case 185 -> { if
                    (
                    !
                    no
                    ) i++; }
            case 186 -> i =
                    b
                    .
                    count
                    ++;
            case 187 -> i =
                    ++
                    ha
                    [
                    plain(
                    1)
                    ];
            case 188 -> ha
                    [
                    x
                    ]
                    ++;
            case 189 -> { Integer q = 1; i = 0;
                    q
                    /=
                    plain(
                    0); }
            case 190 -> { Integer q = 1; i = 0;
                    q
                    +=
                    x; }
            case 191 -> ha[1]++;
            case 192 -> ha[(1)]++;
            case 193 -> ha[1 & 1]++;
            case 194 -> ha[-1 + 2]++;
            case 195 -> ha[j]++;
            case 196 -> ha[ONE]++;
            case 197 -> ha['\1']++;
            case 198 -> ha[+1]++;
            case 199 -> ha[(int) 1]++;
            case 200 -> ha[1 & 1] += 1;
            case 201 -> ha[j] += 1;
            case 202 -> ++ha[ONE];
            case 203 -> ++ha[1 & 1];
            case 204 -> ha[true ? 1 : 2]++;
            case 205 -> ha[(byte) 1]++;
            case 206 -> ha[(1) & 1] -= 2;
            case 207 -> cells[Boxes.ONE]++;
            case 208 -> ha[-(-1)]--;
            case 209 -> cells[1 & 1]++;
            case 210 -> cells[1]++;
            case 211 -> i =
                    Late0
                    .
                    a
                    --;
            case 212 -> i = 2 +
                    (
                    Late1
                    .
                    a
                    )
                    ++;
            case 213 -> i =
                    nob
                    .
                    next
                    .
                    count
                    ++;
            case 214 -> i = 1 +
                    --
                    nob
                    .
                    next
                    .
                    count;
            case 215 -> i =
                    cells
                    [
                    nob
                    .
                    count
                    ]
                    ++;
            default -> { }
        }
    }
}

/** Their first use fails. */
class Late0 {
    static Integer a;
    static int b = 1 / Boxes.cells.length / 2 / (Boxes.cells.length - 2);
}
class Late1 {
    static Integer a;
    static int b = 1 / Boxes.cells.length / 2 / (Boxes.cells.length - 2);
}
