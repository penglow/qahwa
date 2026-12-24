// Tests: which line Java names when an expression has several
class Line04 { static int f; static int z(int v) { return v; } static int t(int a) {
while (
a > 1
&& 5
% (a - 6) > 1)
return 1;
return 2;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
