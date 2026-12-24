// Tests: which line Java names when an expression has several
class Line19 { static int f; static int z(int v) { return v; } static int t(int a) {
if (a == 6) a = 2; else a = 3;
boolean c = !(
z(3) / (a - 2) == 1);
return 2;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
