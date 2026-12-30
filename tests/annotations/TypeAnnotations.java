import java.lang.annotation.*;

@Target(ElementType.TYPE_USE)
@interface T {}

@Target(ElementType.TYPE_USE)
@interface U {}

class TypeAnnotations<@T X> {
    java.util.List<@T String> list = new java.util.ArrayList<>();
    int @T [] nums = new int[2];
    @T String text = "hi";

    @U
    TypeAnnotations(@T X x) {
    }

    @T
    int len(@T String s) {
        return s.length();
    }

    Object cast(Object o) {
        return (@T String) o;
    }

    Object make() {
        return new @T Object();
    }

    static void main(String[] args) {
        TypeAnnotations<String> t = new TypeAnnotations<>("x");
        t.list.add("a");
        t.nums[0] = 5;
        System.out.println(t.len(t.text) + " " + (t.cast("yo") != null) + " " + (t.make() != null) + " " + t.list.size() + " " + t.nums[0]);
    }
}
