public class SynchronizedNulls {
    static Object none() { return null; }
    Object field;
    public static void main(String[] args) {
        Object o = null;
        try { synchronized (o) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        String s = null;
        try { synchronized (s) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        int[] a = null;
        try { synchronized (a) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        SynchronizedNulls x = new SynchronizedNulls();
        try { synchronized (x.field) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        try { synchronized (none()) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        try { synchronized ((Object) null) { System.out.println("no"); } } catch (NullPointerException e) { System.out.println(e.getMessage()); }
        System.out.println("done");
    }
}
