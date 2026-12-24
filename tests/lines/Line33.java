// Tests: which line Java names when an expression has several
class Line33 { static int f; static int z(int v) { return v; } static int t(int a) {
return 1 +
(a == 6 ? 0
: 1)
+ a / f;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
