public class LineOfTextSwitch {
  static String name(int x) { return null; }
  String f; static LineOfTextSwitch z;
  static void p(Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()+" "+e.getMessage()); }
  public static void main(String[] args) {
    try {
      int y = switch (
          name(1)) { case "a" -> 1; default -> 2; };
    } catch (NullPointerException e) { p(e); }
    try {
      int y =
          switch (z.f) { case "a" -> 1; default -> 2; };
    } catch (NullPointerException e) { p(e); }
    try {
      int y =
          switch (args[5]) { case "a" -> 1; default -> 2; };
    } catch (ArrayIndexOutOfBoundsException e) { p(e); }
    try {
      switch (
          name(1)) { case "a" : ; default : };
    } catch (NullPointerException e) { p(e); }
    try {
      switch (
          z.f) { case "a" : ; default : };
    } catch (NullPointerException e) { p(e); }
    String s = null;
    try {
      int y =
          switch (s) { case "a" -> 1; default -> 2; };
    } catch (NullPointerException e) { p(e); }
    try {
      System.out.println("x" +
          switch (s) { case "a" -> 1; default -> 2; });
    } catch (NullPointerException e) { p(e); }
    Integer i = null;
    try {
      int y =
          switch (i) { case 1 -> 1; default -> 2; };
    } catch (NullPointerException e) { p(e); }
    int[] a = {};
    try {
      int y =
          switch (a[0]) { case 1 -> 1; default -> 2; };
    } catch (ArrayIndexOutOfBoundsException e) { p(e); }
  }
}
