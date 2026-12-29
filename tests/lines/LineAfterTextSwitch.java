public class LineAfterTextSwitch {
  static class O { int v; O(int v) { if (v == 0) throw new RuntimeException("zero"); } }
  static void p(Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()+" "+e.getStackTrace()[1].getLineNumber()); }
  static void q(Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
  public static void main(String[] args) {
    String s = "a"; int zero = 0; int k = 1;
    int[] a = new int[3];
    try {
      int y = zero
          + switch (s) {
        case "a" -> 1;
        default -> 2;
      } + new O(0).v;
    } catch (Exception e) { p(e); }
    try {
      int y = a[
          switch (s) {
        case "a" -> 7;
        default -> 2;
      }];
    } catch (Exception e) { q(e); }
    try {
      a[switch (s) {
        case "a" -> 7;
        default -> 2;
      }] = 1;
    } catch (Exception e) { q(e); }
    try {
      a[switch (k) {
        case 1 -> 7;
        default -> 2;
      }] = 1;
    } catch (Exception e) { q(e); }
    try {
      int y = zero
          + switch (k) {
        case 1 -> 1;
        default -> 2;
      } + new O(0).v;
    } catch (Exception e) { p(e); }
    try {
      new O(switch (s) {
        case "a" -> 0;
        default -> 2;
      });
    } catch (Exception e) { p(e); }
    try {
      new O(switch (s) {
        case "a": yield 0;
        default: yield 2;
      });
    } catch (Exception e) { p(e); }
    Integer n = null;
    try {
      int y = switch (s) {
        case "a" -> n;
        default -> 2;
      };
    } catch (Exception e) { q(e); }
  }
}
