import java.util.*;
class CloneSubListExtra {
    static class L extends ArrayList<String> implements Cloneable { }
    public static void main(String[] args) {
        L l = new L();
        l.add("a");
        List<String> c = (List<String>) l.clone();
        c.add("b");
        System.out.println(l + " " + c + " " + (c instanceof ArrayList));
    }
}
