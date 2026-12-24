// Parsing and printing without boxes.
class NumbersAndText {
    public static void main(String[] args) {
        System.out.println(Integer.parseInt("-123") + Integer.parseInt("+7") + Long.parseLong("9000000000"));
        System.out.println(Double.parseDouble(" 1.5e3 ") + Double.parseDouble("0x1p3"));
        System.out.println(Integer.toString(255, 16) + " " + Integer.toBinaryString(-8) + " " + Integer.toHexString(-1) + " " + Long.toString(-5));
        System.out.println(Integer.MAX_VALUE + " " + Long.MIN_VALUE + " " + Double.MAX_VALUE + " " + (int) Character.MAX_VALUE);
        System.out.println(Character.isDigit('5') + " " + Character.isLetter('é') + " " + Character.toUpperCase('q') + " " + Character.getNumericValue('7') + " " + Character.isWhitespace('\n') + " " + Character.isLetterOrDigit('_'));
        System.out.println(Math.max(1, 2L) + " " + Math.abs(-2.5) + " " + Math.sqrt(2) + " " + Math.pow(2, 10) + " " + Math.floor(-1.5) + " " + Math.ceil(-0.5) + " " + Math.round(2.5) + " " + Math.round(-2.5f));
        System.out.println(Math.floorMod(-7, 3) + " " + Math.floorDiv(-7, 3) + " " + Math.abs(Integer.MIN_VALUE) + " " + Math.min(-0.0, 0.0) + " " + Math.signum(-3.0) + " " + Math.hypot(3, 4));
        System.out.println(Integer.compare(3, 5) + " " + Double.compare(0.0, -0.0) + " " + Double.isNaN(0.0 / 0) + " " + Boolean.parseBoolean("TRUE") + " " + Integer.bitCount(255) + " " + Long.numberOfTrailingZeros(8));
    }
}
