public class StaleArraycopy {
    public static void main(String[] a) {
        Object[] o = new Integer[1], s = {"x"};
        try { System.arraycopy(s, 0, o, 0, 1); } catch (ArrayStoreException e) { System.out.println(e.getMessage()); }
        try { o[0] = "a"; } catch (ArrayStoreException e) { System.out.println(e.getMessage()); }
        o[0] = "a";
    }
}
