// A record constructor that delegates with this(...), where the canonical constructor throws
// (JLS 8.10.4, 8.10.4.1).
class UncaughtDelegatingThrows {
    record Range(int low, int high) {
        Range(int single) {
            this(single, single);
            System.out.println("outer sees " + low + " " + high);
        }

        Range(String label, int value) {
            this(value, value - 1);
            System.out.println("label " + label);
        }

        Range(int low, int high) {
            this.low = low;
            this.high = high;
            if (low > high) {
                throw new IllegalArgumentException("low " + low + " above high " + high);
            }
        }

        boolean contains(int value) {
            return value >= low && value <= high;
        }
    }

    static Range single(int value) {
        return new Range(value);
    }

    public static void main(String[] args) {
        Range a = single(4);
        Range b = new Range(1, 10);
        System.out.println(a + " " + b);
        System.out.println(a.contains(4) + " " + b.contains(5) + " " + b.contains(20));
        System.out.println(a.equals(new Range(4)) + " " + a.hashCode());
        System.out.println(b.equals(new Range(1, 10)) + " " + b.hashCode());
        System.out.println("about to delegate badly");
        System.out.println(single(7));
        new Range("bad", 5);
        System.out.println("not reached");
    }
}
