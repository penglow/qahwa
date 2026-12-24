// Tests: which line Java names when an expression has several
class Line12 { static int f; static int z(int v) { return v; } static int t(int a) {
return switch (a) {
case 6 ->
1
/ (a - 6);
default -> 1;
};
}
public static void main(String[] args) { System.out.println(t(6)); }
}
