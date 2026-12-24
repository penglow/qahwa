// Tests: which line Java names when an expression has several
class Line16 { static int f; static int z(int v) { return v; } static int t(int a) {
boolean b = a == 6
|| a == 7
;
b = a != 6
|| 1
/ (a - 6) == 1;
return 1;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
