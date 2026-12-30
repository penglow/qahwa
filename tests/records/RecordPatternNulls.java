// Null values in record patterns: null-matching nested type patterns and failing record patterns (JLS 14.30.1, 14.30.2).
class RecordPatternNulls {
    record Leaf(int x) { }

    record N(String s, Object o, Integer i, Leaf leaf) { }

    record Box<T>(T value) { }

    public static void main(String[] args) {
        N allNull = new N(null, null, null, null);
        N someNull = new N("name", null, null, null);
        System.out.println(allNull instanceof N(String s, Object o, Integer i, Object leaf));
        System.out.println(allNull instanceof N(CharSequence s, Object o, Integer i, Object leaf));
        System.out.println(allNull instanceof N(String s, String o, Integer i, Object leaf));
        System.out.println(allNull instanceof N(String s, Object o, Integer i, Leaf leaf));
        System.out.println(allNull instanceof N(String s, Object o, Integer i, Leaf(int x)));
        System.out.println(allNull instanceof N(_, _, _, _));
        System.out.println(someNull instanceof N(String s, Object o, Integer i, Leaf leaf) ? s : "no");
        if (allNull instanceof N(String s, Object o, Object i, Object leaf)) {
            System.out.println("all null: " + (s == null) + " " + (o == null) + " " + (i == null) + " " + (leaf == null));
        }
        if (someNull instanceof N(String s, Object o, Integer i, Object leaf)) {
            System.out.println("some null: " + s + " " + (o == null) + " " + (i == null) + " " + (leaf == null));
        }
        if (allNull instanceof N(String s, Object o, Integer i, Leaf(int x))) {
            System.out.println("unexpected leaf " + x);
        } else {
            System.out.println("null leaf misses a record pattern");
        }
        if (allNull instanceof N(CharSequence s, Object o, Integer i, Leaf leaf)) {
            System.out.println("bound " + (s == null) + " " + (o == null) + " " + (i == null) + " " + (leaf == null));
        }
        Box<String> nullBox = new Box<>(null);
        Box<Object> earlyObjectBox = new Box<>(null);
        System.out.println(nullBox instanceof Box(String s));
        System.out.println(nullBox instanceof Box(Object o));
        System.out.println(nullBox instanceof Box(CharSequence c));
        System.out.println(earlyObjectBox instanceof Box(Integer i));
        if (nullBox instanceof Box(String s)) {
            System.out.println("string box " + (s == null));
        }
        if (nullBox instanceof Box(Object o)) {
            System.out.println("object box " + (o == null));
        }
        if (nullBox instanceof Box(CharSequence c)) {
            System.out.println("charseq box " + (c == null));
        }
        Box<Object> objectBox = new Box<>(null);
        System.out.println(objectBox instanceof Box(Object o));
        System.out.println(objectBox instanceof Box(String s));
        System.out.println(objectBox instanceof Box(CharSequence c));
        Box<? extends String> extendsBox = new Box<>(null);
        System.out.println(extendsBox instanceof Box(String s));
        System.out.println(extendsBox instanceof Box(Object o));
        System.out.println(extendsBox instanceof Box(CharSequence c));
        Box<?> wildBox = new Box<>(null);
        System.out.println(wildBox instanceof Box(Object o));
        System.out.println(wildBox instanceof Box(String s));
        Object nullLeafHolder = new N("x", "y", 1, null);
        System.out.println(nullLeafHolder instanceof N(String s, String o, Integer i, Leaf(int x)));
        System.out.println(nullLeafHolder instanceof N(String s, String o, Integer i, Object l));
        System.out.println(null instanceof Box(var v));
        System.out.println(null instanceof N(_, _, _, _));
        Object thing = nullBox;
        System.out.println(thing instanceof Box(_));
    }
}
