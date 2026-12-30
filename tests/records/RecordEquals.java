// Equality of records: component order, null, NaN, signed zero, boxes, arrays, type arguments (JLS 8.10.3).
class RecordEquals {
    static StringBuilder log = new StringBuilder();

    static class Loud {
        final String name;
        final int value;
        final boolean nullOk;

        Loud(String name, int value) {
            this(name, value, false);
        }

        Loud(String name, int value, boolean nullOk) {
            this.name = name;
            this.value = value;
            this.nullOk = nullOk;
        }

        public boolean equals(Object o) {
            log.append("eq(" + name + "," + (o instanceof Loud l ? l.name : String.valueOf(o)) + ") ");
            if (o == null) {
                return nullOk;
            }
            return o instanceof Loud l && l.value == value;
        }

        public int hashCode() {
            log.append("hc(" + name + ") ");
            return value;
        }

        public String toString() {
            return name;
        }
    }

    record R(Loud a, Loud b, int n) { }

    record F(float f) { }

    record D(double d) { }

    record Box<T>(T value) { }

    record Other(int x) { }

    record Arr(int[] a, String[] b) { }

    static void show(String label, boolean value) {
        System.out.println(label + ": " + value + " [" + log + "]");
        log.setLength(0);
    }

    public static void main(String[] args) {
        R r1 = new R(new Loud("a", 1), new Loud("b", 2), 3);
        R r2 = new R(new Loud("a2", 1), new Loud("b2", 2), 3);
        show("same components", r1.equals(r2));
        R r3 = new R(new Loud("a", 1), new Loud("b", 9), 3);
        show("second differs", r1.equals(r3));
        R r4 = new R(new Loud("a", 9), new Loud("b", 2), 3);
        show("first differs", r1.equals(r4));
        R r5 = new R(new Loud("a", 9), new Loud("b", 9), 4);
        show("int differs", r1.equals(r5));
        show("self", r1.equals(r1));
        show("null", r1.equals(null));
        show("other class", r1.equals(new Other(3)));
        R null1 = new R(new Loud("a", 1, true), null, 3);
        R null2 = new R(null, null, 3);
        show("loud equals null", null1.equals(null2));
        show("null against loud", null2.equals(null1));
        System.out.println("float NaN " + new F(Float.NaN).equals(new F(Float.intBitsToFloat(0x7fc00001))));
        System.out.println("float zero " + new F(0.0f).equals(new F(-0.0f)));
        System.out.println("double NaN " + new D(Double.NaN).equals(new D(Double.longBitsToDouble(0x7ff8000000000001L))));
        System.out.println("double zero " + new D(0.0).equals(new D(-0.0)));
        System.out.println("box float NaN " + new Box<>(Float.NaN).equals(new Box<>(Float.intBitsToFloat(0x7fc00001))));
        System.out.println("box float zero " + new Box<>(0.0f).equals(new Box<>(-0.0f)));
        System.out.println("box double zero " + new Box<>(0.0).equals(new Box<>(-0.0)));
        System.out.println("null box " + new Box<>(null).equals(new Box<>(null)));
        System.out.println("null vs value " + new Box<>(null).equals(new Box<>("x")));
        System.out.println("string vs int " + new Box<>("x").equals(new Box<>(1)));
        Box<String> asString = new Box<>("x");
        Box<Object> asObject = new Box<>("x");
        System.out.println("same class other type argument " + asString.equals(asObject));
        System.out.println("integer vs long " + new Box<>(1).equals(new Box<>(1L)));
        int[] a = { 1, 2 };
        int[] b = { 1, 2 };
        System.out.println("array same ref " + new Arr(a, null).equals(new Arr(a, null)));
        System.out.println("array other ref " + new Arr(a, null).equals(new Arr(b, null)));
        System.out.println("array both null " + new Arr(null, null).equals(new Arr(null, null)));
        System.out.println("array vs null " + new Arr(a, null).equals(new Arr(null, null)));
    }
}
