import java.util.*;
class CloneSubList {
    static class L extends ArrayList<String> implements Cloneable { }
    public static void main(String[] args) {
        L l = new L();
        l.add("a");
        System.out.println(l.clone());
    }
}
