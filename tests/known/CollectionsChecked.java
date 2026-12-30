import java.util.*;
class CollectionsChecked {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Class<String> c = (Class<String>) (Class) "".getClass();
        List<String> l = Collections.checkedList(new ArrayList<>(), c);
        l.add("a");
        try {
            ((List) l).add(1);
        } catch (ClassCastException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
