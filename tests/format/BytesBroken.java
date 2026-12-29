import java.nio.charset.StandardCharsets;

// Wrong UTF-8, characters outside the basic plane, and lone surrogates.
class BytesBroken {
    static String dump(byte[] data) {
        String s = "";
        for (int i = 0; i < data.length; i++) s += (i == 0 ? "" : " ") + (data[i] & 0xFF);
        return s;
    }

    static String units(String s) {
        String out = "";
        for (int i = 0; i < s.length(); i++) out += (i == 0 ? "" : ",") + (int) s.charAt(i);
        return out;
    }

    public static void main(String[] args) {
        byte[][] bad = {
            {(byte) 0xC3, 0x28},
            {(byte) 0xE2, (byte) 0x82},
            {(byte) 0xFF, (byte) 0xFE},
            {(byte) 0xC0, (byte) 0xAF},
            {(byte) 0x80},
            {(byte) 0xED, (byte) 0xA0, (byte) 0xBD},
            {(byte) 0xF0, (byte) 0x9F, (byte) 0x98, (byte) 0x80},
        };
        for (int i = 0; i < bad.length; i++) {
            String decoded = new String(bad[i], StandardCharsets.UTF_8);
            System.out.println(dump(bad[i]) + " -> len=" + decoded.length() + " units=" + units(decoded)
                + " bytes=" + dump(decoded.getBytes(StandardCharsets.UTF_8)));
        }

        String plane = "a😀b";
        System.out.println("plane length=" + plane.length() + " points=" + plane.codePointCount(0, plane.length())
            + " at1=" + plane.codePointAt(1) + " utf8=" + dump(plane.getBytes(StandardCharsets.UTF_8)));
        System.out.println("plane round trip: " + plane.equals(new String(plane.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8)));

        String high = String.valueOf((char) 0xD83D);
        String low = String.valueOf((char) 0xDE00);
        String[] singles = {high, low, high + low};
        String[] labels = {"high", "low", "pair"};
        for (int i = 0; i < singles.length; i++) {
            String s = singles[i];
            System.out.println(labels[i] + " len=" + s.length() + " units=" + units(s)
                + " utf8=" + dump(s.getBytes(StandardCharsets.UTF_8))
                + " ascii=" + dump(s.getBytes(StandardCharsets.US_ASCII))
                + " latin=" + dump(s.getBytes(StandardCharsets.ISO_8859_1))
                + " utf16=" + dump(s.getBytes(StandardCharsets.UTF_16)));
            System.out.println("  decoded units=" + units(new String(s.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8)));
            System.out.println("  utf16 round trip units=" + units(new String(s.getBytes(StandardCharsets.UTF_16), StandardCharsets.UTF_16)));
        }
    }
}
