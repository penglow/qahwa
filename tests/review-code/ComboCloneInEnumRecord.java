import java.util.*;

public class ComboCloneInEnumRecord {
    enum Kind implements Cloneable {
        A, B;
        Object tryClone() {
            try { return clone(); }
            catch (CloneNotSupportedException e) { return "CNSE"; }
        }
    }

    record Holder(int[] data, ArrayList<String> list) implements Cloneable {
        public Holder clone() {
            try { return (Holder) super.clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }

    record Plain(int x) {
        Object tryClone() {
            try { return super.clone(); }
            catch (CloneNotSupportedException e) { return "CNSE:" + e.getMessage(); }
        }
    }

    static class SubHolder implements Cloneable {
        int a;
        SubHolder(int a) { this.a = a; }
        public Object clone() throws CloneNotSupportedException { return super.clone(); }
    }

    public static void main(String[] args) {
        System.out.println("enumClone=" + Kind.A.tryClone());
        ArrayList<String> list = new ArrayList<>(List.of("x", "y"));
        int[] data = { 1, 2, 3 };
        Holder h1 = new Holder(data, list);
        Holder h2 = h1.clone();
        System.out.println("hEq=" + h1.equals(h2) + " hDiff=" + (h1 != h2) + " sameArr=" + (h1.data() == h2.data()) + " sameList=" + (h1.list() == h2.list()));
        System.out.println("plain=" + new Plain(5).tryClone());
        try {
            SubHolder sh = new SubHolder(7);
            SubHolder sh2 = (SubHolder) sh.clone();
            System.out.println("sh=" + sh2.a + "," + (sh != sh2));
        } catch (CloneNotSupportedException e) {
            System.out.println("shFail");
        }
    }
}
