import java.nio.charset.StandardCharsets;

// US_ASCII, ISO_8859_1, UTF_16, and new String with an offset and a length.
class BytesCharsets {
    static String dump(byte[] data) {
        String s = "";
        for (int i = 0; i < data.length; i++) s += (i == 0 ? "" : " ") + (data[i] & 0xFF);
        return s;
    }

    public static void main(String[] args) {
        String s = "Aé€中😀";
        byte[] ascii = s.getBytes(StandardCharsets.US_ASCII);
        byte[] latin = s.getBytes(StandardCharsets.ISO_8859_1);
        byte[] utf16 = s.getBytes(StandardCharsets.UTF_16);
        byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
        System.out.println("ASCII: " + dump(ascii) + " -> " + new String(ascii, StandardCharsets.US_ASCII));
        System.out.println("LATIN: " + dump(latin) + " -> " + new String(latin, StandardCharsets.ISO_8859_1));
        System.out.println("UTF16: " + dump(utf16) + " -> " + new String(utf16, StandardCharsets.UTF_16));
        System.out.println("UTF8:  " + dump(utf8) + " -> " + new String(utf8, StandardCharsets.UTF_8));
        System.out.println("UTF16 round trip: " + s.equals(new String(utf16, StandardCharsets.UTF_16)));

        byte[] text = "abcdef".getBytes(StandardCharsets.US_ASCII);
        System.out.println("[" + new String(text, 1, 3) + "] [" + new String(text, 0, 6) + "] [" + new String(text, 3, 0) + "]");
        System.out.println("[" + new String(text, 1, 3, StandardCharsets.UTF_8) + "] [" + new String(text, 2, 2, StandardCharsets.ISO_8859_1) + "]");

        byte[] accent = "aé".getBytes(StandardCharsets.UTF_8);
        String cut = new String(accent, 0, 2, StandardCharsets.UTF_8);
        System.out.println("cut length=" + cut.length() + " second=" + (int) cut.charAt(1));
        System.out.println("whole accent=[" + new String(accent, 1, 2, StandardCharsets.UTF_8) + "]");

        byte[] bom = {(byte) 0xFE, (byte) 0xFF, 0, 65};
        System.out.println("BOM: [" + new String(bom, StandardCharsets.UTF_16) + "] len=" + new String(bom, StandardCharsets.UTF_16).length());
    }
}
