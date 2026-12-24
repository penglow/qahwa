// Tests: halves of characters printed one by one
class LoneSurrogates { static void main(String[] a) {
  System.out.print('\uD83D'); System.out.print('\uDE00'); System.out.print("|");
  System.out.print('\uD83D'); System.out.print("x|");
  System.out.print('\uDE00'); System.out.print("|");
  System.out.print("\uD83D"); System.out.print("\uDE00|");
  System.out.print("\uD83Dx|");
  System.out.print('\uD83D'); System.out.print('\uD83D'); System.out.print('\uDE00'); System.out.print("|");
  System.out.print('\uD83D'); System.out.print(1); System.out.println();
  System.out.println('\uD83D'); System.out.println('\uDE00');
  System.out.print('\uD83D');
} }
