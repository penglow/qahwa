// Tests: which line Java names when an expression has several
class Line38 { static int f; static int z(int v) { return v; } static int t(int a) {
return a
/ f /
z(1) / z(
2) ;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
