// A user-written equals method that throws: the trace names the method and its throwing line
// (JLS 8.10.3).
class UncaughtUserEquals {
    record Key(String name, int version) {
        public boolean equals(Object other) {
            if (!(other instanceof Key k)) {
                throw new IllegalArgumentException("not a key: " + other);
            }
            if (version < 0) {
                throw new IllegalStateException("bad version " + version);
            }
            return name.equals(k.name) && version == k.version;
        }

        public int hashCode() {
            return name.hashCode() * 31 + version;
        }

        public String toString() {
            return "Key[" + name + "," + version + "]";
        }
    }

    static Key make(String name, int version) {
        return new Key(name, version);
    }

    public static void main(String[] args) {
        Key a = make("alpha", 1);
        Key b = make("alpha", 1);
        Key c = make("beta", 2);
        System.out.println(a);
        System.out.println(b);
        System.out.println(c);
        System.out.println(a.equals(b));
        System.out.println(a.equals(c));
        System.out.println(a.hashCode() == b.hashCode());
        System.out.println(a.hashCode());
        try {
            a.equals("text");
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        Key bad = make("bad", -1);
        System.out.println(bad);
        System.out.println("about to compare a bad key");
        System.out.println(bad.equals(a));
        System.out.println("not reached");
    }
}
