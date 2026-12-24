public class Examples {
    public static void main(String[] args) {
        System.out.println(System.getProperty("java.version") + " " + 2e23 + " " + 1e-323 + " " + Double.MIN_VALUE + " " + 100.0 + " " + 1e7 + " " + 1e-4
            + " " + 0.1f + " " + -0.0 + " | %.2f(1.005)=" + String.format("%.2f", 1.005) + " %.2f(2.675)=" + String.format("%.2f", 2.675)
            + " %.0f(2.5)=" + String.format("%.0f", 2.5) + " %,d=" + String.format("%,d", 1234567) + " %x(-1)=" + String.format("%x", -1)
            + " %s(1e7)=" + String.format("%s", 1e7) + " | MIN " + Integer.MIN_VALUE + " " + Long.MIN_VALUE);
        System.out.println("float: %.10f(0.1f)=" + String.format("%.10f", 0.1f) + " %.2f(1.005f)=" + String.format("%.2f", 1.005f) + " %e=" + String.format("%.3e", 1234.5675) + " %g=" + String.format("%.3g", 0.0001234));
        for (int victim = 1; victim <= 4; victim++) {
            var list = new java.util.ArrayList<>(java.util.List.of(1, 2, 3, 4));
            String result;
            try { for (Integer x : list) if (x == victim) list.remove(x); result = "no exception"; }
            catch (java.util.ConcurrentModificationException e) { result = "CME"; }
            System.out.println("for-each over [1,2,3,4] removing " + victim + ": " + result + " " + list);
        }
    }
}
