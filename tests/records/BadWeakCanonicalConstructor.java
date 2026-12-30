// JLS 8.10.4: a canonical constructor of a public record must be public.
public record BadWeakCanonicalConstructor(int x) {
    BadWeakCanonicalConstructor(int x) {
        this.x = x;
    }
}
