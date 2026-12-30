public class SwitchMixedBoxAndType {
    static String testInteger(Integer i) {
        return switch (i) {
            case null -> "NULL";
            case 0 -> "ZERO";
            case 1, 2 -> "SMALL:" + i;
            case Integer x when x < 0 -> "NEG:" + x;
            case Integer x when x > 100 -> "BIG:" + x;
            case Integer x -> "MID:" + x;
        };
    }

    static String testChar(Character c) {
        return switch (c) {
            case 'a' -> "a";
            case 'z' -> "z";
            case null -> "null";
            case Character ch when ch < 'm' -> "low:" + ch;
            default -> "high:" + c;
        };
    }

    static String testByte(Byte b) {
        return switch (b) {
            case -128 -> "min";
            case 127 -> "max";
            case 0 -> "zero";
            case Byte x when x < 0 -> "neg:" + x;
            case Byte x -> "pos:" + x;
            case null -> "null";
        };
    }

    static String testShort(Short s) {
        return switch (s) {
            case -32768 -> "min";
            case 32767 -> "max";
            case Short x when x == 1000 -> "k";
            case null, default -> "d:" + s;
        };
    }

    static String testString(String s) {
        return switch (s) {
            case null -> "NULL";
            case "a" -> "A";
            case "FB", "Ea" -> "HASH_COLL:" + s;
            case String x when x.length() > 3 -> "LONG:" + x;
            case String x -> "STR:" + x;
        };
    }

    static String testStringNoNull(String s) {
        try {
            return switch (s) {
                case "x" -> "X";
                case String t when t.isEmpty() -> "EMPTY";
                case String t -> "T:" + t;
            };
        } catch (NullPointerException e) {
            return "NPE:" + e.getMessage();
        }
    }

    static String testIntNoPattern(Integer i) {
        try {
            return switch (i) {
                case 1 -> "one";
                case 2 -> "two";
                default -> "other";
            };
        } catch (NullPointerException e) {
            return "NPE";
        }
    }

    public static void main(String[] args) {
        for (Integer i : new Integer[] { null, -5, 0, 1, 2, 50, 200 }) {
            System.out.println("I:" + testInteger(i));
        }
        for (Character c : new Character[] { null, 'a', 'b', 'm', 'z' }) {
            System.out.println("C:" + testChar(c));
        }
        for (Byte b : new Byte[] { null, (byte) -128, (byte) -1, (byte) 0, (byte) 5, (byte) 127 }) {
            System.out.println("B:" + testByte(b));
        }
        for (Short s : new Short[] { null, Short.MIN_VALUE, (short) 1000, Short.MAX_VALUE, (short) 7 }) {
            System.out.println("S:" + testShort(s));
        }
        for (String s : new String[] { null, "a", "FB", "Ea", "xy", "hello" }) {
            System.out.println("STR:" + testString(s));
        }
        for (String s : new String[] { null, "x", "", "y" }) {
            System.out.println("SNN:" + testStringNoNull(s));
        }
        System.out.println("INP:" + testIntNoPattern(null));
        System.out.println("INP:" + testIntNoPattern(1));
    }
}
