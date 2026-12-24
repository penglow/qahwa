// Tests: which line Java names when an expression has several
class Line43 { static int f; static int z(int v) { return v; } static int t(int a) {
z(1); return -
a / f;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
