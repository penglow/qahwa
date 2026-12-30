public class ClassNamesEdge {
    static class Member {}
    static class $Dollar {}
    static class EndsDollar$ {}
    static class Has$Mid {}
    static class EndsNum$1 {}
    interface Face {}

    static void show(String label, Class<?> c) {
        System.out.println(label
            + " | name=" + c.getName()
            + " | simple=" + c.getSimpleName()
            + " | type=" + c.getTypeName()
            + " | pkg=" + c.getPackageName()
            + " | anon=" + c.isAnonymousClass()
            + " | iface=" + c.isInterface()
            + " | arr=" + c.isArray()
            + " | prim=" + c.isPrimitive()
            + " | enum=" + c.isEnum()
            + " | rec=" + c.isRecord());
    }

    public static void main(String[] args) {
        class Local {}
        Runnable anon = new Runnable() { public void run() {} };
        Runnable lam = () -> {};
        record Rec(int x) {}
        enum En { A, B }

        show("top", ClassNamesEdge.class);
        show("member", Member.class);
        show("dollar", $Dollar.class);
        show("endsDollar", EndsDollar$.class);
        show("hasMid", Has$Mid.class);
        show("endsNum", EndsNum$1.class);
        show("face", Face.class);
        show("local", Local.class);
        show("anon", anon.getClass());
        show("rec", Rec.class);
        show("en", En.class);
        show("int", int.class);
        show("void", void.class);
        show("intArr", int[].class);
        show("intArr2", int[][].class);
        show("strArr", String[].class);
        show("localArr", new Local[0].getClass());
        show("anonArr", new Object[] { anon }.getClass());
        System.out.println("compInt=" + int[][].class.getComponentType().getName());
        System.out.println("compStr=" + String[].class.getComponentType().getName());
        System.out.println("compNonArr=" + String.class.getComponentType());
        System.out.println("lamIsRec=" + lam.getClass().isRecord() + " isEnum=" + lam.getClass().isEnum());
    }
}
