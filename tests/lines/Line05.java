// Tests: which line Java names when an expression has several
class Line05 { static int f; static int z(int v) { return v; } static int t(int a) {
return a > 0
? 5 /
(a - 6)
: 1;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
