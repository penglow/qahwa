// Canonical, compact and other constructors of records (JLS 8.10.4, 8.10.4.1, 8.10.4.2).
class RecordConstructors {
    static StringBuilder log = new StringBuilder();
    record Rational(int num, int denom) {
        private static int gcd(int a, int b) {
            return b == 0 ? Math.abs(a) : gcd(b, a % b);
        }

        Rational {
            log.append("compact " + num + "/" + denom + " ");
            if (denom == 0) {
                throw new IllegalArgumentException("zero denominator");
            }
            int g = gcd(num, denom);
            num /= g;
            denom /= g;
        }
    }
    record Canon(int x, int y) {
        Canon(int x, int y) {
            this.x = x;
            log.append("after x ");
            see(this);
            this.y = y;
            log.append("after y ");
            see(this);
        }

        static void see(Canon c) {
            log.append("see " + c.x() + "," + c.y() + " ");
        }
    }
    record Delegating(int x, int y) {
        Delegating(int x) {
            this(x, 1);
            log.append("outer done ");
        }

        Delegating(int x, int y) {
            this.x = x + y;
            this.y = y;
            log.append("inner " + this.x + " ");
        }
    }
    record Varargs(int... xs) {
        Varargs {
            log.append("varargs " + xs.length + " ");
            xs = new int[] { 9, 8 };
        }
    }
    record AlwaysThrows(int x) {
        AlwaysThrows {
            throw new IllegalStateException("bad " + x);
        }
    }
    record CanonThrows(int x) {
        CanonThrows(int x) {
            throw new IllegalArgumentException("canon " + x);
        }
    }
    record AccessorsInCompact(String name) {
        AccessorsInCompact {
            log.append("field=" + this.name() + " text=" + this + " ");
        }
    }

    public static void main(String[] args) {
        Rational half = new Rational(2, 4);
        System.out.println(log + "=> " + half);
        log.setLength(0);
        Rational neg = new Rational(-3, 9);
        System.out.println(log + "=> " + neg);
        log.setLength(0);
        try {
            new Rational(1, 0);
        } catch (IllegalArgumentException e) {
            System.out.println(log + "caught " + e.getMessage());
        }
        log.setLength(0);
        Canon c = new Canon(3, 4);
        System.out.println(log + "=> " + c);
        log.setLength(0);
        Delegating d = new Delegating(5);
        System.out.println(log + "=> " + d);
        log.setLength(0);
        Varargs v = new Varargs(1, 2, 3);
        System.out.println(log + "=> length " + v.xs().length);
        log.setLength(0);
        Varargs v0 = new Varargs();
        System.out.println(log + "=> length " + v0.xs().length);
        log.setLength(0);
        try {
            new AlwaysThrows(2);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
        try {
            new CanonThrows(3);
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        log.setLength(0);
        AccessorsInCompact a = new AccessorsInCompact("hi");
        System.out.println(log + "=> " + a);
        System.out.println(new Rational(6, 8).equals(new Rational(3, 4)) + " " + new Rational(6, 8) + " " + new Rational(6, 8).hashCode());
        System.out.println(new Rational(1, 2).equals(new Rational(2, 4)) + " " + (new Rational(1, 2).hashCode() == new Rational(2, 4).hashCode()));
    }
}
