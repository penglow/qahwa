// Character, Byte and Short selectors with constants, null and default.
class CharBoxSwitch {
    static String letter(Character c) {
        return switch (c) {
            case null -> "null";
            case 'a', 'e', 'i', 'o', 'u' -> "vowel";
            case 'A', 'E', 'I', 'O', 'U' -> "big vowel";
            case 'z' -> "last";
            default -> "consonant";
        };
    }

    static String digit(Character c) {
        return switch (c) {
            case null -> "none";
            case '0', '1', '2' -> "small digit";
            case '7', '8', '9' -> "big digit";
            default -> "not small digit";
        };
    }

    static String bytes(Byte b) {
        return switch (b) {
            case null -> "null";
            case 0 -> "zero";
            case 127 -> "max";
            default -> "byte:" + b;
        };
    }

    static String shorts(Short s) {
        return switch (s) {
            case null -> "null";
            case 0 -> "zero";
            case 32767 -> "max";
            default -> "short:" + s;
        };
    }

    public static void main(String[] args) {
        Character[] chars = { null, 'a', 'E', 'z', 'm', '0', '8' };
        for (Character c : chars) {
            System.out.println(c + " " + letter(c) + " | " + digit(c));
        }
        Byte[] bytes = { null, 0, 127, -1 };
        for (Byte b : bytes) {
            System.out.println("byte " + b + " -> " + bytes(b));
        }
        Short[] shorts = { null, 0, 32767, 5 };
        for (Short s : shorts) {
            System.out.println("short " + s + " -> " + shorts(s));
        }
        Character boxed = Character.valueOf('q');
        System.out.println("char is letter=" + (boxed instanceof Character));
        char primitive = 'a';
        switch (primitive) {
            case 'a':
                System.out.println("primitive a");
                break;
            default:
                System.out.println("primitive other");
        }
    }
}
