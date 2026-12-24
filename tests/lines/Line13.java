// Tests: which line Java names when an expression has several
class Line13 { static int f; static int z(int v) { return v; } static int t(int a) {
int q
= 5, r
= q / (a - 6);
return r;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
