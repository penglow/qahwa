// JLS 6.4: a pattern variable cannot shadow a formal parameter.
class BadShadowParam {
    static void show(Object o, String s) {
        if (o instanceof String s) {
            System.out.println(s);
        }
    }
}
