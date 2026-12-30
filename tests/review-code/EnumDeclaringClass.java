public class EnumDeclaringClass {
    enum Plain { A, B }
    enum WithBody {
        X { int f() { return 1; } },
        Y;
        int f() { return 2; }
    }
    enum AllBody {
        P { int f() { return 1; } },
        Q { int f() { return 2; } };
        abstract int f();
    }

    public static void main(String[] args) {
        System.out.println("Plain.A: cls=" + Plain.A.getClass().getName()
            + " decl=" + Plain.A.getDeclaringClass().getName()
            + " eq=" + (Plain.A.getClass() == Plain.A.getDeclaringClass())
            + " isEnum=" + Plain.A.getClass().isEnum());
        System.out.println("WithBody.X: cls=" + WithBody.X.getClass().getName()
            + " decl=" + WithBody.X.getDeclaringClass().getName()
            + " eq=" + (WithBody.X.getClass() == WithBody.X.getDeclaringClass())
            + " isEnum=" + WithBody.X.getClass().isEnum()
            + " declIsEnum=" + WithBody.X.getDeclaringClass().isEnum());
        System.out.println("WithBody.Y: cls=" + WithBody.Y.getClass().getName()
            + " eq=" + (WithBody.Y.getClass() == WithBody.Y.getDeclaringClass())
            + " isEnum=" + WithBody.Y.getClass().isEnum());
        System.out.println("AllBody.P: cls=" + AllBody.P.getClass().getName()
            + " decl=" + AllBody.P.getDeclaringClass().getName()
            + " eq=" + (AllBody.P.getClass() == AllBody.P.getDeclaringClass())
            + " isEnum=" + AllBody.P.getClass().isEnum()
            + " declIsEnum=" + AllBody.P.getDeclaringClass().isEnum());
        System.out.println("AllBody.class: isEnum=" + AllBody.class.isEnum()
            + " name=" + AllBody.class.getName()
            + " ecLen=" + AllBody.class.getEnumConstants().length);
        System.out.println("WithBody.X.class ec=" + WithBody.X.getClass().getEnumConstants());
        System.out.println("AllBody.P.class ec=" + AllBody.P.getClass().getEnumConstants());
    }
}
