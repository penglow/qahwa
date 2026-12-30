// Primitive and reference components in record patterns, without preview conversions (JLS 14.30.1, 14.30.3).
class RecordPatternBoxing {
    record Prims(boolean z, byte b, short s, char c, int i, long l, float f, double d) { }

    record Boxed(Integer i, Long l, Double d, Boolean z, Character c) { }

    record Ref(String s, Object o, Number n) { }

    record Holder(Object value) { }

    record Empty() { }

    public static void main(String[] args) {
        Prims prims = new Prims(true, (byte) 5, (short) 300, 'x', 70000, 1L << 40, 1.5f, -2.5);
        System.out.println(prims instanceof Prims(boolean z, byte b, short s, char c, int i, long l, float f, double d));
        if (prims instanceof Prims(boolean z, byte b, short s, char c, int i, long l, float f, double d)) {
            System.out.println(z + " " + b + " " + s + " " + c + " " + i + " " + l + " " + f + " " + d);
        }
        if (prims instanceof Prims(var z, var b, var s, var c, var i, var l, var f, var d)) {
            System.out.println(i + b + s + l + c + (z ? 1 : 0) + (f > 0 ? 1 : 0) + (d < 0 ? 1 : 0));
        }
        System.out.println(prims instanceof Prims(_, _, _, _, _, _, _, _));
        System.out.println(prims instanceof Prims(boolean _, byte _, short _, char _, int _, long _, float _, double _));
        System.out.println(prims instanceof Prims(_, _, _, _, int i, _, _, _) ? i : -1);
        System.out.println(prims instanceof Prims(_, _, _, char c, _, _, _, _) ? c : '?');
        Boxed boxed = new Boxed(Integer.valueOf(42), Long.valueOf(99), Double.valueOf(1.5), Boolean.FALSE, Character.valueOf('z'));
        System.out.println(boxed instanceof Boxed(Integer i, Long l, Double d, Boolean z, Character c));
        if (boxed instanceof Boxed(Integer i, Long l, Double d, Boolean z, Character c)) {
            System.out.println(i + l + d + (z ? 1 : 0) + c);
        }
        System.out.println(boxed instanceof Boxed(Number n1, Number n2, Number n3, Object o, Object c));
        System.out.println(boxed instanceof Boxed(Object o1, Object o2, Object o3, Object o4, Object o5));
        System.out.println(boxed instanceof Boxed(Comparable<?> c1, Comparable<?> c2, Comparable<?> c3, _, _));
        if (boxed instanceof Boxed(var i, var l, var d, var z, var c)) {
            System.out.println(i.intValue() + l.longValue() + d.doubleValue() + (z ? 1 : 0) + c.charValue());
        }
        Boxed nulls = new Boxed(null, null, null, null, null);
        System.out.println(nulls instanceof Boxed(Integer i, Long l, Double d, Boolean z, Character c));
        System.out.println(nulls instanceof Boxed(Number n1, Number n2, Number n3, Boolean z, Object o));
        System.out.println(nulls instanceof Boxed(Object o1, Object o2, Object o3, Object o4, Object o5));
        Ref ref = new Ref("hello", Integer.valueOf(7), Integer.valueOf(9));
        if (ref instanceof Ref(CharSequence c, String s, Integer i)) {
            System.out.println(c.length() + " " + s.length() + " " + i);
        }
        System.out.println(ref instanceof Ref(String s, Object o, Number n));
        System.out.println(ref instanceof Ref(Comparable<?> c, Object o, Object n));
        System.out.println(ref instanceof Ref(String s, String o, Integer n));
        Ref nullRef = new Ref(null, null, null);
        System.out.println(nullRef instanceof Ref(CharSequence c, Object o, Number n));
        System.out.println(nullRef instanceof Ref(String s, String o, Integer n));
        if (nullRef instanceof Ref(CharSequence c, var o, var n)) {
            System.out.println((c == null) + " " + (o == null) + " " + (n == null));
        }
        System.out.println(new Holder(new Ref(null, null, null)) instanceof Holder(Ref(String s, Object o, Number n)));
        System.out.println(new Holder(null) instanceof Holder(Ref(String s, Object o, Number n)));
        System.out.println(new Holder(null) instanceof Holder(Object o));
        System.out.println(new Holder(null) instanceof Holder(Empty()));
        System.out.println(new Holder(new Empty()) instanceof Holder(Empty()));
        System.out.println(new Holder(new Empty()) instanceof Holder(Object o) ? o.getClass().getSimpleName() : "none");
        System.out.println(new Holder(Integer.valueOf(1)) instanceof Holder(Integer i) ? i + 1 : -1);
        System.out.println(new Holder("text") instanceof Holder(String s) ? s.length() : -1);
        System.out.println(new Holder("text") instanceof Holder(Integer i));
        System.out.println(new Holder(Integer.valueOf(1)) instanceof Holder(Number n) ? n.intValue() : -1);
    }
}
