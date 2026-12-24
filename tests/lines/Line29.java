// Tests: which line Java names when an expression has several
class Line29 { static int f; static int z(int v) { return v; } static int t(int a) {
a = switch (z(
1
)) {
default -> {
yield
a / f; }
};
return 1;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
