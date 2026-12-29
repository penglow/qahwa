import java.nio.charset.StandardCharsets;

// getBytes() and new String(byte[]) with UTF-8 text of every kind.
class BytesUtf8 {
    static String dump(byte[] data) {
        String s = "";
        for (int i = 0; i < data.length; i++) s += (i == 0 ? "" : " ") + (data[i] & 0xFF);
        return s;
    }

    public static void main(String[] args) {
        String[] samples = {"Hello", "café", "€", "a😀b", "中文", ""};
        for (int i = 0; i < samples.length; i++) {
            String s = samples[i];
            byte[] byDefault = s.getBytes();
            byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
            System.out.println("text=[" + s + "] len=" + s.length());
            System.out.println("  getBytes(): " + dump(byDefault));
            System.out.println("  UTF_8:      " + dump(utf8));
            System.out.println("  back default=[" + new String(byDefault) + "] utf8=[" + new String(utf8, StandardCharsets.UTF_8) + "]");
            System.out.println("  round trip: " + s.equals(new String(utf8, StandardCharsets.UTF_8)));
        }
        byte[] raw = {65, (byte) 0xC3, (byte) 0xA9};
        System.out.println("raw default=[" + new String(raw) + "] utf8=[" + new String(raw, StandardCharsets.UTF_8) + "]");
    }
}
