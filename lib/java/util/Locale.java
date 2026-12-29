package java.util;

public final class Locale {
    public static final Locale ENGLISH = new Locale("en", "");
    public static final Locale US = new Locale("en", "US");
    public static final Locale UK = new Locale("en", "GB");
    public static final Locale ROOT = new Locale("", "");

    private final String language, country;

    private Locale(String language, String country) {
        this.language = language;
        this.country = country;
    }
    public static Locale getDefault() {
        return US;
    }
    public String getLanguage() {
        return language;
    }
    public String getCountry() {
        return country;
    }
    public final String toString() {
        return country.length() == 0 ? language : language + "_" + country;
    }
}
