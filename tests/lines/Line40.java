// Tests: which line Java names when an expression has several
class Line40 { static int f; static int z(int v) { return v; } static int t(int a) {
return z(1) + switch (a) {
case 1 -> 1;
default -> { 
int k = 0; yield k; }
} / f
;
}
public static void main(String[] args) { System.out.println(t(6)); }
}
