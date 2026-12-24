// Parameters with the names of types in front of `.this` and `.super`.
interface I { default int g() { return 1; } }
public class ShadowedTypes implements I {
    int x = 3;
    int f(int ShadowedTypes) { return ShadowedTypes.this.x + ShadowedTypes; }
    int h(int I) { return I.super.g() + I; }
    public static void main(String[] a) { System.out.println(new ShadowedTypes().f(4) + new ShadowedTypes().h(2)); }
}
