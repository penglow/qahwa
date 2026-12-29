package java.util.stream;

final class BuildingInts extends Ends.ToInts implements IntStream.Builder {
    BuildingInts() {
        super(-1);
    }
    public void accept(int t) {
        if (a == null) Fail.state();
        super.accept(t);
    }
    public IntStream build() {
        if (a == null) Fail.state();
        IntStream s = Arrays.stream(a, 0, size);
        a = null;
        return s;
    }
}
