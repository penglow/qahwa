// Tests: which line Java names when an expression has several
class Line01 { static int f; static int z(int v) { return v; } static int t(int a) {
int x = a
+ 1
/ (a - 6);
return x;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
