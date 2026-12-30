// Constant labels for Byte, Short, Character and Integer wrapper selectors.
class BoxedConstants {
    static String bytes(Byte value) {
        return switch (value) {
            case null -> "null";
            case -128 -> "min";
            case 0 -> "zero";
            case 127 -> "max";
            default -> "other:" + value;
        };
    }

    static String shorts(Short value) {
        return switch (value) {
            case null -> "null";
            case -32768 -> "min";
            case 0 -> "zero";
            case 1 -> "one";
            case 32767 -> "max";
            default -> "other:" + value;
        };
    }

    static String integers(Integer value) {
        return switch (value) {
            case null -> "null";
            case -1 -> "minus one";
            case 0 -> "zero";
            case 127 -> "byte max";
            case 128 -> "byte max plus one";
            default -> "other:" + value;
        };
    }

    static String chars(Character value) {
        return switch (value) {
            case null -> "null";
            case 'a' -> "a";
            case 'b' -> "b";
            case 'z' -> "z";
            default -> "other:" + value;
        };
    }

    public static void main(String[] args) {
        Byte[] bytes = { null, -128, 0, 127, 5 };
        for (Byte b : bytes) System.out.println("byte " + b + " " + bytes(b));
        Short[] shorts = { null, -32768, 0, 1, 32767, 9 };
        for (Short s : shorts) System.out.println("short " + s + " " + shorts(s));
        Integer[] integers = { null, -1, 0, 127, 128, 500 };
        for (Integer i : integers) System.out.println("int " + i + " " + integers(i));
        Character[] chars = { null, 'a', 'b', 'z', 'q' };
        for (Character c : chars) System.out.println("char " + c + " " + chars(c));
        System.out.println("sum=" + integers(127).length() + integers(128).length());
    }
}
