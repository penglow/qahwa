import java.util.*;
public class LineOfUnboxing {
  static Integer half(Integer x) { return x % 2 == 0 ? x / 2 : null; }
  Integer own(Integer x) { return null; }
  public static void main(String[] args) {
    List<Integer> list = List.of(3);
    try {
      int y = half(
          list
          .get(0));
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    try {
      int y = 1 + half(
          list.get(0));
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    try {
      int y = LineOfUnboxing.half(
          list.get(0));
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    try {
      int[] a = {1};
      a[half(
          list.get(0))]++;
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    try {
      int y = half(list
          .get(0));
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    try {
      if (half(
          list.get(0)) > 2) return;
    } catch (NullPointerException e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
  }
}
