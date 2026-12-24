// Tests: which line Java names when an expression has several
class Line30 { static int f; static int z(int v) { return v; } static int t(int a) {
return z(1) == 1
&& a
/ f == 1 ? 1 : 2;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
