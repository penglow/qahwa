class Receivers {
    int n = 3;

    Receivers(int n) {
        this.n = n;
    }

    int plus(Receivers this, int x) {
        return n + x;
    }

    class Inner {
        int k;

        Inner(Receivers Receivers.this, int k) {
            this.k = k + n;
        }

        int get(Inner this) {
            return k;
        }
    }

    static class Nested<T> {
        int a = 1;

        int get(Nested<T> this) {
            return a;
        }
    }

    static void main(String[] args) {
        Receivers r = new Receivers(40);
        Receivers.Inner in = r.new Inner(2);
        Nested<String> s = new Nested<>();
        System.out.println(r.plus(2) + " " + in.get() + " " + s.get());
    }
}
