// Tests: which line Java names when an expression has several
class Line32 { static int f; static int z(int v) { return v; } static int t(int a) {
return a / switch (a) {
default -> 0;
}
;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
