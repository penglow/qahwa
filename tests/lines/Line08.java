// Tests: which line Java names when an expression has several
class Line08 { static int f; static int z(int v) { return v; } static int t(int a) {
z(1); a =
z(2)
+ 3
/ (a - 6);
return a;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
