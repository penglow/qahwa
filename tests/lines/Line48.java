// Tests: which line Java names when an expression has several
class Line48 { static int f; static int z(int v) { return v; } static int t(int a) {
return switch (a) { case 6: 
yield 1
/ f; default: yield 2; };
}
public static void main(String[] args) { System.out.println(t(6)); }
}
