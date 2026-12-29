// Recursive expression tree with else-if chains of pattern variables (JLS 6.3.2.2, 6.4).
class Expr {
    interface Node {
    }

    static class Num implements Node {
        final int v;
        Num(int v) { this.v = v; }
    }

    static class Add implements Node {
        final Node l, r;
        Add(Node l, Node r) {
            this.l = l;
            this.r = r;
        }
    }

    static class Mul implements Node {
        final Node l, r;
        Mul(Node l, Node r) {
            this.l = l;
            this.r = r;
        }
    }

    static class Neg implements Node {
        final Node inner;
        Neg(Node inner) {
            this.inner = inner;
        }
    }

    static class Var implements Node {
        final String name;
        final int value;
        Var(String name, int value) {
            this.name = name;
            this.value = value;
        }
    }

    static int eval(Object o) {
        if (o instanceof Num n) {
            return n.v;
        } else if (o instanceof Add a) {
            return eval(a.l) + eval(a.r);
        } else if (o instanceof Mul m) {
            return eval(m.l) * eval(m.r);
        } else if (o instanceof Neg n) {
            return -eval(n.inner);
        } else if (o instanceof Var v) {
            return v.value;
        }
        throw new IllegalArgumentException("bad node");
    }

    static String show(Object o) {
        if (o instanceof Num n) {
            return "" + n.v;
        } else if (o instanceof Add a) {
            return "(" + show(a.l) + "+" + show(a.r) + ")";
        } else if (o instanceof Mul m) {
            return "(" + show(m.l) + "*" + show(m.r) + ")";
        } else if (o instanceof Neg n) {
            return "-" + show(n.inner);
        } else if (o instanceof Var v) {
            return v.name;
        }
        return "?";
    }

    static int size(Object o) {
        if (o instanceof Num n) {
            return 1;
        } else if (o instanceof Add a) {
            return 1 + size(a.l) + size(a.r);
        } else if (o instanceof Mul m) {
            return 1 + size(m.l) + size(m.r);
        } else if (o instanceof Neg n) {
            return 1 + size(n.inner);
        } else if (o instanceof Var v) {
            return 1;
        }
        return 0;
    }

    public static void main(String[] args) {
        Node n = new Add(new Mul(new Num(2), new Var("x", 3)), new Neg(new Num(4)));
        System.out.println(show(n) + " = " + eval(n) + " size " + size(n));
        Node n2 = new Mul(new Add(new Var("a", 5), new Num(1)), new Neg(new Var("b", 2)));
        System.out.println(show(n2) + " = " + eval(n2) + " size " + size(n2));
        System.out.println(show(null) + " " + size("not a node"));
        try {
            eval(Integer.valueOf(1));
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
    }
}
