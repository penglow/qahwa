public class EnumBodyFieldsOrdinal {
    enum Rich {
        FIRST(10) {
            int f1 = 100;
            int f2 = 200;
            int compute() { return super.compute() + f1 + f2; }
        },
        SECOND(20) {
            int g1 = 300;
            int g2 = 400;
            int g3 = 500;
            String tag = "sec";
            int compute() { return super.compute() + g1 + g2 + g3 + tag.length(); }
        },
        THIRD(30),
        FOURTH(40) {
            static final int K = 7;
            int h = K * 2;
            int compute() { return super.compute() + h; }
        },
        FIFTH(50);

        final int base;
        Rich(int base) { this.base = base; }
        int compute() { return base; }
    }

    public static void main(String[] args) {
        for (Rich r : Rich.values()) {
            System.out.println(r.name() + " ord=" + r.ordinal() + " comp=" + r.compute()
                + " decl=" + r.getDeclaringClass().getName()
                + " anon=" + r.getClass().isAnonymousClass()
                + " isEnum=" + r.getClass().isEnum());
        }
        for (Rich r : Rich.values()) {
            int s = switch (r) {
                case FIRST -> 1;
                case SECOND -> 2;
                case THIRD -> 3;
                case FOURTH -> 4;
                case FIFTH -> 5;
            };
            System.out.println("sw:" + r + "=" + s);
        }
        System.out.println("valueOf THIRD=" + Rich.valueOf("THIRD").ordinal());
        System.out.println("valueOf FIFTH=" + Rich.valueOf("FIFTH").ordinal());
    }
}
