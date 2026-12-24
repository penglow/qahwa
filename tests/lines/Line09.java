// Tests: which line Java names when an expression has several
class Line09 { static int f; static int z(int v) { return v; } static int t(int a) {
for (int i = 0;
i < 3;
i +=
1 / (a - 6))
a = 6;
return a;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
