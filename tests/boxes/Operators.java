/** JLS 15.14, 15.15, 15.17 to 15.24, 15.26: every operator on boxes. */
class Operators {
    static Integer field = 1;
    static Integer[] cells = {1, 2, 3};
    static int calls;
    static int next() { return calls++; }
    Long count = 0L;

    public static void main(String[] args) {
        Integer a = 7, b = 2;
        System.out.println((a + b) + " " + (a - b) + " " + a * b + " " + a / b + " " + a % b + " " + (a << b) + " " + (a >> b) + " " + (a >>> b));
        System.out.println((a & b) + " " + (a | b) + " " + (a ^ b) + " " + -a + " " + +a + " " + ~a);
        System.out.println((a < b) + " " + (a > b) + " " + (a <= 7) + " " + (a >= 7.5) + " " + (a != 7) + " " + (a == 7));
        Boolean t = true, f = false;
        System.out.println((t && f) + " " + (t || f) + " " + !t + " " + (t & f) + " " + (t ^ f) + " " + (t == true) + " " + (t ? 1 : 2));
        Integer old = a;
        a++;
        ++a;
        System.out.println(a + " " + old + " " + a++ + " " + --a + " " + a-- + " " + a);
        a += 5;
        a *= 2;
        a <<= 1;
        a %= 11;
        a /= 2;
        System.out.println(a);
        field += 3;
        field++;
        System.out.println(field + " " + (field += field) + " " + field--);
        cells[next()] += 10;
        cells[next()]++;
        ++cells[next()];
        System.out.println(cells[0] + " " + cells[1] + " " + cells[2] + " " + calls);
        Character c = 'a';
        c++;
        System.out.println(c + " " + (c + 1) + " " + (char) (c + 1));
        Byte n = 127;
        n++;
        Short s = 5;
        s--;
        System.out.println(n + " " + s);
        Double d = 1.5;
        d += 1;
        d++;
        d /= 2;
        System.out.println(d + " " + (d + a) + " " + (d > a));
        Operators o = new Operators();
        o.count++;
        o.count += 2;
        System.out.println(o.count + " " + o.count.hashCode());
        t &= f;
        t |= true;
        t ^= true;
        System.out.println(t);
        String x = "s" + a + t + c + d;
        x += a;
        System.out.println(x);
        int p = 3;
        p += a;
        p += d;
        long q = 1;
        q += a;
        System.out.println(p + " " + q);
        Integer w = 200, v = 200;
        System.out.println((w <= v && w >= v && w != v) + " " + (w == v + 0));
    }
}
