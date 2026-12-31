package qahwa;

// The full regular expression engine, reached from String only for patterns that are not literals.
class Rx {
    static boolean matches(String s, String regex) {
        return java.util.regex.Pattern.matches(regex, s);
    }

    static String replaceAll(String s, String regex, String replacement) {
        return java.util.regex.Pattern.compile(regex).matcher(s).replaceAll(replacement);
    }

    static String replaceFirst(String s, String regex, String replacement) {
        return java.util.regex.Pattern.compile(regex).matcher(s).replaceFirst(replacement);
    }

    static String[] split(String s, String regex, int limit) {
        return java.util.regex.Pattern.compile(regex).split(s, limit);
    }

    static String[] splitWithDelimiters(String s, String regex, int limit) {
        return java.util.regex.Pattern.compile(regex).splitWithDelimiters(s, limit);
    }
}
