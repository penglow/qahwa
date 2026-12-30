// Every kind of selector: String, boxes, primitives, arrays, Long/Boolean boxes.
class SelectorTypes {
    static String stringSwitch(String s) {
        return switch (s) {
            case null -> "null";
            case "a", "b" -> "small";
            case "hello" -> "hello";
            default -> "len" + s.length();
        };
    }

    static String intBox(Integer i) {
        return switch (i) {
            case null -> "null";
            case 1 -> "one";
            case 2 -> "two";
            default -> "other";
        };
    }

    static String intBoxPatterns(Integer i) {
        return switch (i) {
            case Integer x when x > 10 -> "big";
            case Integer x -> "small:" + x;
        };
    }

    static String charBox(Character c) {
        return switch (c) {
            case null -> "null";
            case 'a' -> "a";
            case 'b' -> "b";
            default -> "c";
        };
    }

    static String byteBox(Byte b) {
        return switch (b) {
            case null -> "null";
            case 1 -> "one";
            default -> "byte";
        };
    }

    static String shortBox(Short s) {
        return switch (s) {
            case null -> "null";
            case 2 -> "two";
            default -> "short";
        };
    }

    static String longBox(Long l) {
        return switch (l) {
            case Long x when x < 0 -> "neg";
            case Long x when x == 0 -> "zero";
            case Long x -> "pos";
        };
    }

    static String boolBox(Boolean b) {
        return switch (b) {
            case Boolean x when x -> "yes";
            case Boolean x -> "no";
        };
    }

    static int primitiveInt(int x) {
        return switch (x) {
            case 1, 2 -> 10;
            case 3 -> 30;
            default -> 0;
        };
    }

    static String primitiveChar(char c) {
        return switch (c) {
            case 'x' -> "x";
            default -> "other";
        };
    }

    static int arraySelector(int[] a) {
        return switch (a) {
            case int[] values -> values.length;
        };
    }

    public static void main(String[] args) {
        System.out.println(stringSwitch(null) + " " + stringSwitch("a") + " " + stringSwitch("hello") + " " + stringSwitch("xyz"));
        System.out.println(intBox(null) + " " + intBox(1) + " " + intBox(5) + " " + intBoxPatterns(11) + " " + intBoxPatterns(3));
        System.out.println(charBox(null) + " " + charBox('a') + " " + charBox('z'));
        System.out.println(byteBox(null) + " " + byteBox((byte) 1) + " " + byteBox((byte) 9));
        System.out.println(shortBox(null) + " " + shortBox((short) 2) + " " + shortBox((short) 9));
        System.out.println(longBox(null) + " " + longBox(-1L) + " " + longBox(0L) + " " + longBox(8L));
        System.out.println(boolBox(Boolean.TRUE) + " " + boolBox(Boolean.FALSE) + " " + boolBox(null));
        System.out.println(primitiveInt(1) + " " + primitiveInt(3) + " " + primitiveInt(4));
        System.out.println(primitiveChar('x') + " " + primitiveChar('q'));
        System.out.println(arraySelector(new int[] { 1, 2, 3 }) + " " + arraySelector(new int[0]));
    }
}
