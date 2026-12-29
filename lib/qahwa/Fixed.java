package qahwa;

// Fixed-point text of a double with six fraction digits, as String.format("%f") makes it.
class Fixed {
    static String of(double x) {
        if (x != x) return "NaN";
        if (x == Double.POSITIVE_INFINITY) return "Infinity";
        if (x == Double.NEGATIVE_INFINITY) return "-Infinity";
        String s = Text.of(x);
        boolean negative = s.charAt(0) == '-';
        if (negative) s = s.substring(1);
        int e = s.indexOf('E');
        String mantissa = e < 0 ? s : s.substring(0, e);
        int exponent = e < 0 ? 0 : Integer.parseInt(s.substring(e + 1));
        int dot = mantissa.indexOf('.');
        String digits = dot < 0 ? mantissa : mantissa.substring(0, dot) + mantissa.substring(dot + 1);
        int fraction = dot < 0 ? 0 : mantissa.length() - dot - 1;
        int shift = exponent - fraction + 6;
        String number;
        if (shift >= 0) number = digits + zeros(shift);
        else {
            int cut = -shift;
            if (cut > digits.length()) number = "0";
            else {
                number = digits.substring(0, digits.length() - cut);
                if (digits.charAt(digits.length() - cut) >= '5') number = plusOne(number);
                if (number.length() == 0) number = "0";
            }
        }
        int at = number.length() - 6;
        String text = at <= 0 ? "0." + zeros(-at) + number : number.substring(0, at) + "." + number.substring(at);
        return negative ? "-" + text : text;
    }

    static String zeros(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append('0');
        return b.toString();
    }

    static String plusOne(String d) {
        int i = d.length();
        while (i > 0 && d.charAt(i - 1) == '9') i--;
        if (i == 0) return "1" + zeros(d.length());
        return d.substring(0, i - 1) + (char) (d.charAt(i - 1) + 1) + zeros(d.length() - i);
    }
}
