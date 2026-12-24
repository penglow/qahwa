// Tests: the trace of a failing initializer
class InitNested {
    static int z = 0;
    static int g() { return B3.f(); }
    public static void main(String[] args) { 
        System.out.println(
          g()); }
}
class B3 {
    static int y = C3.h();
    static int f() { return 1; }
}
class C3 {
    static { 
       int q = 1;
       q /= InitNested.z; }
    static int h() { return 1; }
}
