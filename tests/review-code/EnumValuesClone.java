import java.util.function.Supplier;

public class EnumValuesClone {
    enum E { A, B, C }
    enum Empty {}

    public static void main(String[] args) {
        E[] v1 = E.values();
        E[] v2 = E.values();
        System.out.println("diffArr=" + (v1 != v2));
        v1[0] = null;
        System.out.println("stillA=" + E.values()[0]);
        Supplier<E[]> sup = E::values;
        System.out.println("supLen=" + sup.get().length);
        System.out.println("emptyLen=" + Empty.values().length);
        System.out.println("emptyDiff=" + (Empty.values() != Empty.values()));
        E[] ec1 = E.class.getEnumConstants();
        E[] ec2 = E.class.getEnumConstants();
        System.out.println("ecDiff=" + (ec1 != ec2));
        ec1[1] = null;
        System.out.println("ecStillB=" + E.class.getEnumConstants()[1]);
        System.out.println("nonEnum=" + String.class.getEnumConstants());
        System.out.println("prim=" + int.class.getEnumConstants());
        System.out.println("arr=" + E[].class.getEnumConstants());
        System.out.println("emptyEcLen=" + Empty.class.getEnumConstants().length);
    }
}
