// Tests: which line Java names when an expression has several
class Line15 { static int f; static int z(int v) { return v; } static int t(int a) {
a = z(3) + 1 +
z(1 / (a - 6)) + 2 +
z(2);
return a;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
