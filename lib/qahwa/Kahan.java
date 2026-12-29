package qahwa;

// Kahan summation of doubles, with a plain sum for infinities.
class Kahan {
    double sum, rest, plain;

    void add(double x) {
        plain += x;
        double y = x + rest;
        double t = sum + y;
        rest = y - (t - sum);
        sum = t;
    }

    double total() {
        if (sum == 0.0 && rest == 0.0) return sum;
        double s = sum + rest;
        return Double.isNaN(s) && Double.isInfinite(plain) ? plain : s;
    }
}
