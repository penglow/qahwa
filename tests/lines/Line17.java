// Tests: which line Java names when an expression has several
class Line17 { static int f; static int z(int v) { return v; } static int t(int a) {
a = a == 6
? z(1) + z(
2)
/ (a - 6)
: 2;
return 1;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
