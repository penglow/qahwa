// Tests: which line Java names when an expression has several
class Line10 { static int f; static int z(int v) { return v; } static int t(int a) {
do {
a = 6;
} while (1
/ (a - 6) > 0);
return a;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
