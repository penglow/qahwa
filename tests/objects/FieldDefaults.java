// Fields start with the default value of their type (JLS 4.12.5).
class FieldDefaults {
    boolean z; byte b; short s; char c; int i; long l; float f; double d; Object o; String t; int[] a;
    static String shared;

    public static void main(String[] args) {
        FieldDefaults x = new FieldDefaults();
        System.out.println(x.z);
        System.out.println(x.b + x.s + x.c + x.i + x.l);
        System.out.println((int) x.c);
        System.out.println(x.f);
        System.out.println(x.d);
        System.out.println(x.o);
        System.out.println(x.t);
        System.out.println(x.a == null);
        System.out.println(shared);
    }
}
