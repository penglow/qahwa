public class ComboExceptionInRecordToString {
    static class Bad {
        final String mode;
        Bad(String mode) { this.mode = mode; }
        public String toString() {
            if ("ts".equals(mode)) throw new IllegalStateException("bad-ts");
            return "Bad(" + mode + ")";
        }
        public int hashCode() {
            if ("hc".equals(mode)) throw new IllegalArgumentException("bad-hc");
            return mode.hashCode();
        }
        public boolean equals(Object o) {
            if ("eq".equals(mode)) throw new UnsupportedOperationException("bad-eq");
            return o instanceof Bad b && mode.equals(b.mode);
        }
    }

    record Wrap(int a, Bad b) {}

    public static void main(String[] args) {
        for (String mode : new String[] { "ok", "ts", "hc", "eq" }) {
            Wrap w1 = new Wrap(1, new Bad(mode));
            Wrap w2 = new Wrap(1, new Bad(mode));
            try { System.out.println(mode + " ts=" + w1.toString()); }
            catch (RuntimeException e) { System.out.println(mode + " tsEx=" + e.getClass().getSimpleName() + ":" + e.getMessage()); }
            try { System.out.println(mode + " hc=" + w1.hashCode()); }
            catch (RuntimeException e) { System.out.println(mode + " hcEx=" + e.getClass().getSimpleName() + ":" + e.getMessage()); }
            try { System.out.println(mode + " eq=" + w1.equals(w2)); }
            catch (RuntimeException e) { System.out.println(mode + " eqEx=" + e.getClass().getSimpleName() + ":" + e.getMessage()); }
        }
        Wrap diff = new Wrap(2, new Bad("eq"));
        Wrap eqMode = new Wrap(1, new Bad("eq"));
        try { System.out.println("diffA eq=" + eqMode.equals(diff)); }
        catch (RuntimeException e) { System.out.println("diffA eqEx=" + e.getMessage()); }
    }
}
