public class RecordEvalOrder {
    static final StringBuilder log = new StringBuilder();

    static final class Probe {
        final String id;
        final boolean eq;
        final boolean throwOnEq;

        Probe(String id, boolean eq, boolean throwOnEq) {
            this.id = id;
            this.eq = eq;
            this.throwOnEq = throwOnEq;
        }

        public boolean equals(Object o) {
            log.append("eq(").append(id).append(");");
            if (throwOnEq) throw new IllegalStateException("eq:" + id);
            return eq;
        }

        public int hashCode() {
            log.append("hc(").append(id).append(");");
            return id.length();
        }

        public String toString() {
            log.append("ts(").append(id).append(");");
            return id;
        }
    }

    record Tri(Probe a, Probe b, Probe c) {}

    public static void main(String[] args) {
        Tri t1 = new Tri(new Probe("1", true, false), new Probe("2", false, false), new Probe("3", true, false));
        Tri t2 = new Tri(new Probe("A", true, false), new Probe("B", false, false), new Probe("C", true, false));
        log.setLength(0);
        System.out.println("eq=" + t1.equals(t2) + " | " + log);

        log.setLength(0);
        System.out.println("hc=" + t1.hashCode() + " | " + log);

        log.setLength(0);
        System.out.println("ts=" + t1 + " | " + log);

        Tri e1 = new Tri(new Probe("1", true, true), new Probe("2", true, false), new Probe("3", true, true));
        Tri e2 = new Tri(new Probe("A", true, true), new Probe("B", true, false), new Probe("C", true, true));
        log.setLength(0);
        try {
            t1.equals(e2);
        } catch (IllegalStateException ex) {
            System.out.println("ex1=" + ex.getMessage() + " | " + log);
        }
        log.setLength(0);
        try {
            e1.equals(t2);
        } catch (IllegalStateException ex) {
            System.out.println("ex2=" + ex.getMessage() + " | " + log);
        }
    }
}
