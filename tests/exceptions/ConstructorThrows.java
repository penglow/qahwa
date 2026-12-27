/** JLS 8.8.5, 12.5: exceptions from constructors, field initializers, instance blocks, super constructors and anonymous classes. */
class ConstructorThrows {
    static int baseFields = 0;
    static int subFields = 0;
    static int anonFields = 0;

    static class Base {
        int a = initBase();
        Base(int k) {
            System.out.println("Base ctor " + k + " a=" + a);
            if (k == 1) throw new IllegalStateException("base ctor fail " + k);
        }
        int initBase() {
            baseFields++;
            System.out.println("Base field init " + baseFields);
            return 10;
        }
        int hook() { return 1; }
        public String toString() { return "Base a=" + a; }
    }

    static class Sub extends Base {
        int b = initSub("sub field b");
        int c;
        {
            System.out.println("Sub block c=" + c);
            c = 30;
        }
        Sub(int k) {
            super(k);
            System.out.println("Sub ctor " + k + " b=" + b + " c=" + c);
            if (k == 2) throw new IllegalArgumentException("sub ctor fail " + k);
        }
        int initSub(String tag) {
            subFields++;
            System.out.println(tag + " " + subFields + " hook=" + hook());
            return 20;
        }
        int hook() { return 2; }
        public String toString() { return "Sub a=" + a + " b=" + b + " c=" + c; }
    }

    static class FieldFails {
        int x = 1;
        int bad = boom();
        int y = 2;
        FieldFails() { System.out.println("FieldFails ctor"); }
        int boom() {
            System.out.println("FieldFails boom x=" + x);
            throw new RuntimeException("field boom");
        }
    }

    static class BlockFails {
        int x;
        {
            x = 5;
            System.out.println("BlockFails block x=" + x);
            if (x == 5) throw new IllegalStateException("block fail");
        }
        BlockFails() { System.out.println("BlockFails ctor"); }
    }

    static class CheckedCtor {
        CheckedCtor(boolean fail) throws java.io.IOException {
            if (fail) throw new java.io.IOException("checked ctor");
            System.out.println("CheckedCtor ok");
        }
    }

    static class AnonBase {
        int b = 1;
        AnonBase() { System.out.println("AnonBase ctor"); }
    }

    public static void main(String[] args) {
        try {
            Sub s = new Sub(0);
            System.out.println("made " + s + " baseFields=" + baseFields + " subFields=" + subFields);
        } catch (RuntimeException e) {
            System.out.println("no " + e);
        }
        try {
            new Sub(1);
        } catch (RuntimeException e) {
            System.out.println("sub1 caught " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        System.out.println("after sub1 baseFields=" + baseFields + " subFields=" + subFields);
        try {
            new Sub(2);
        } catch (RuntimeException e) {
            System.out.println("sub2 caught " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        System.out.println("after sub2 baseFields=" + baseFields + " subFields=" + subFields);
        try {
            new FieldFails();
        } catch (RuntimeException e) {
            System.out.println("field caught " + e.getMessage());
        }
        try {
            new BlockFails();
        } catch (RuntimeException e) {
            System.out.println("block caught " + e.getMessage());
        }
        try {
            new CheckedCtor(true);
        } catch (java.io.IOException e) {
            System.out.println("checked caught " + e.getMessage());
        }
        try {
            new CheckedCtor(false);
        } catch (java.io.IOException e) {
            System.out.println("unexpected");
        }
        try {
            AnonBase ab = new AnonBase() {
                int q = anonInit();
                {
                    System.out.println("anon block q=" + q);
                    if (q == 7) throw new IllegalStateException("anon block fail");
                }
                int anonInit() {
                    anonFields++;
                    System.out.println("anon field " + anonFields);
                    return 7;
                }
            };
            System.out.println("anon made " + ab);
        } catch (RuntimeException e) {
            System.out.println("anon caught " + e.getMessage() + " anonFields=" + anonFields);
        }
        try {
            AnonBase ab2 = new AnonBase() {
                {
                    System.out.println("anon2 init");
                    if (anonFields == 1) throw new IllegalStateException("anon2 fail");
                }
            };
            System.out.println("anon2 made " + ab2);
        } catch (RuntimeException e) {
            System.out.println("anon2 caught " + e.getMessage());
        }
        System.out.println("end");
    }
}
