import java.util.*;
class WrongElement {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        List raw = new ArrayList();
        raw.add("text");
        raw.add(5);
        List<String> l = raw;
        for (Object o : l) System.out.println(o);
        for (String s : l) System.out.println(s.length());
    }
}
