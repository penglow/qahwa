// Tests: which line Java names when an expression has several
class Line50 { static int f; static int z(int v) { return v; } static int t(int a) {
boolean b = !(a == 6
? a / f == 1 :
false); return 1;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
