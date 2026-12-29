public class TextBlockBlanks {
  public static void main(String[] args) {
    String a = """
　　x　
　y
　""";
    for (char c : a.toCharArray()) System.out.print((int) c + " ");
    System.out.println();
  }
}
