/** JLS 5.1.6, 5.5, 15.5, 15.16, 15.20.2: casting and instanceof. */
class Casts {
    static final String OK = "ok";

    static void caught(String label, Throwable t) {
        System.out.println(label + ": " + t.getClass().getSimpleName());
    }

    // jls: 5.1.6-200#3
    static void checkedNarrowingFails() {
        Object o = "text";
        try { Integer i = (Integer) o; System.out.println(i); } catch (ClassCastException e) { caught("bad", e); }
        Object n = Integer.valueOf(3);
        Number num = (Number) n;
        System.out.println("good: " + num);
    }

    // jls: 5.1.6.3-300-B-A-A
    static void ordinaryClassToClass() {
        Object o = Integer.valueOf(1);
        Number n = (Number) o;
        try { Integer i = (Integer) o; System.out.println("valid: " + n + " " + i); } catch (ClassCastException e) { caught("unexpected", e); }
        Object s = "text";
        try { Integer i = (Integer) s; System.out.println(i); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 5.1.6.3-300-B-A-B
    static void ordinaryClassToInterface() {
        Object good = new StringBuilder();
        CharSequence cs = (CharSequence) good;
        System.out.println("valid: " + cs.length());
        Object bad = new Object();
        try { Runnable r = (Runnable) bad; System.out.println(r); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 5.1.6.3-300-B-A-C
    static void ordinaryClassToArray() {
        Object o = new Object();
        try { int[] a = (int[]) o; System.out.println(a.length); } catch (ClassCastException e) { caught("int[]", e); }
        try { String[] a = (String[]) o; System.out.println(a.length); } catch (ClassCastException e) { caught("String[]", e); }
    }

    // jls: 5.1.6.3-300-B-C-A
    static void arrayToClass() {
        Object o = new int[1];
        Object x = (Object) o;
        System.out.println("Object: " + (x == o));
        try { String s = (String) o; System.out.println(s); } catch (ClassCastException e) { caught("String", e); }
    }

    // jls: 5.1.6.3-300-B-C-B
    static void arrayToInterface() {
        Object o = new int[1];
        java.io.Serializable s = (java.io.Serializable) o;
        Cloneable c = (Cloneable) o;
        System.out.println("valid: " + (s == o) + " " + (c == o));
        try { Runnable r = (Runnable) o; System.out.println(r); } catch (ClassCastException e) { caught("Runnable", e); }
    }

    // jls: 5.1.6.3-300-B-C-C
    static void arrayToArray() {
        Object prim = new int[2];
        int[] same = (int[]) prim;
        System.out.println("same primitive: " + same.length);
        try { long[] bad = (long[]) prim; System.out.println(bad.length); } catch (ClassCastException e) { caught("other primitive", e); }
        Object refs = new String[2];
        Object[] up = (Object[]) refs;
        System.out.println("reference up: " + up.length);
        try { Integer[] bad = (Integer[]) refs; System.out.println(bad.length); } catch (ClassCastException e) { caught("other reference", e); }
        Object nested = new String[1][];
        Object[][] ok = (Object[][]) nested;
        System.out.println("nested: " + ok.length);
    }

    // jls: 5.5-140#1
    static void castingContextCheck() {
        Object o = Integer.valueOf(1);
        try { String s = (String) o; System.out.println(s); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 15.5-110-C#3
    static void referenceConversionCheck() {
        Object o = Integer.valueOf(1);
        try { Runnable r = (Runnable) o; System.out.println(r); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 15.5-210-A
    static void castRunTimeError() {
        Object o = new Object();
        try { String s = (String) o; System.out.println(s); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 15.6-200-G
    static void castExpressionThrows() {
        Object o = "text";
        try { Integer i = (Integer) o; System.out.println(i); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 15.16-400
    static void impermissibleCast() {
        Object o = Double.valueOf(1.5);
        try { String s = (String) o; System.out.println(s); } catch (ClassCastException e) { caught("bad", e); }
    }

    // jls: 15.20.2-200-C-B
    static void instanceofNonMatch() {
        Object o = "text";
        System.out.println((o instanceof String) + " " + (o instanceof Integer) + " " + (o instanceof CharSequence));
    }

    public static void main(String[] args) {
        System.out.println(OK);
        checkedNarrowingFails();
        ordinaryClassToClass();
        ordinaryClassToInterface();
        ordinaryClassToArray();
        arrayToClass();
        arrayToInterface();
        arrayToArray();
        castingContextCheck();
        referenceConversionCheck();
        castRunTimeError();
        castExpressionThrows();
        impermissibleCast();
        instanceofNonMatch();
    }
}
