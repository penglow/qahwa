public class LineOfBoxedArm {
  static class In { int k; In(int x) { k = 1 / x; } int g() { return 1 / 0; } }
  static Integer sb = 0; static LineOfBoxedArm nul;  int f;
  static void p(int n, Exception e) { StackTraceElement[] t = e.getStackTrace(); System.out.println(n+" "+t[t.length-1].getLineNumber()); }
  public static void main(String[] args) {
    int w = 0; Integer lb = 0; boolean b = args.length == 0; Integer x; int[] a = {}; int i; Object o;
    try {
      x = b
        ? new In(w)
          .k
        : null;
    } catch (Exception e) { p(1, e); }
    try {
      x = b
        ? a[0]
           + 1
        : null;
    } catch (Exception e) { p(2, e); }
    try {
      x = b
        ? nul
           .f
        : null;
    } catch (Exception e) { p(3, e); }
    try {
      x = b
        ? 1 - nul.f
           - 1
        : null;
    } catch (Exception e) { p(4, e); }
    try {
      x = switch (w) { case 0 ->
          1 - nul.f
           - 1;
          default -> null; };
    } catch (Exception e) { p(5, e); }
    try {
      o = b
        ? a[0]
           + 1
        : "s";
    } catch (Exception e) { p(6, e); }
    try {
      i = b
        ? a[0]
           + 1
        : 2;
    } catch (Exception e) { p(7, e); }
    try {
      x =
         a[0]
           + 1;
    } catch (Exception e) { p(8, e); }
    try {
      i = 5
        / (lb /=
           1);
    } catch (Exception e) { p(9, e); }
    try {
      i = 5
        /
           (lb /= 1);
    } catch (Exception e) { p(10, e); }
    try {
      i = 5
        /
           (lb *= 1);
    } catch (Exception e) { p(11, e); }
    try {
      i = 5
        /
           (w /= 1);
    } catch (Exception e) { p(12, e); }
    try {
      i = 5
        /
           (lb / 1);
    } catch (Exception e) { p(13, e); }
    try {
      i = 5
        /
           (sb %= 1);
    } catch (Exception e) { p(14, e); }
    try {
      i = 5
        /
           (sb += 0);
    } catch (Exception e) { p(15, e); }
    try {
      i = 5
        %
           sb--;
    } catch (Exception e) { p(16, e); }
  }
}
