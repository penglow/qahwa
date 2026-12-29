import java.util.Locale;

// The same format with Locale.US, Locale.ENGLISH, Locale.ROOT and null.
class FormatLocale {
    static String text(Locale locale) {
        return String.format(locale, "%,d | %+.2f | %e | %g | %s | %S | %c", 1234567, -1234.5, 0.000123, 1234567.0, "mix", "mix", 'é');
    }

    public static void main(String[] args) {
        String us = text(Locale.US);
        String english = text(Locale.ENGLISH);
        String root = text(Locale.ROOT);
        String none = text((Locale) null);
        System.out.println("US:      " + us);
        System.out.println("ENGLISH: " + english);
        System.out.println("ROOT:    " + root);
        System.out.println("null:    " + none);
        System.out.println("all equal: " + (us.equals(english) && us.equals(root) && us.equals(none)));
        System.out.printf(Locale.US, "printf US: %,d %.2f%n", 9876, 12.345);
        System.out.format(Locale.ROOT, "format ROOT: %,d %.2f%n", 9876, 12.345);
        System.out.println(Locale.US.getLanguage() + " " + Locale.ENGLISH.getLanguage() + " " + Locale.ROOT.getLanguage() + "|");
        System.out.println("minus: " + String.format(Locale.US, "%(,.2f", -1234.5));
        System.out.println("zero: " + String.format((Locale) null, "%08.2f", -3.5));
    }
}
