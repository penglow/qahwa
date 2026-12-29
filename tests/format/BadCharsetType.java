import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

// A charset name is a String, not a Charset.
class BadCharsetType {
    static void show(Charset charset) {
        System.out.println(charset.name());
    }

    static Charset utf8() {
        return StandardCharsets.UTF_8;
    }

    public static void main(String[] args) {
        Charset good = utf8();
        show(good);
        System.out.println(good == StandardCharsets.UTF_8);
        // The name is only text; Charset.forName turns it into a Charset.
        Charset charset = "UTF-8";
        System.out.println(charset);
    }
}
