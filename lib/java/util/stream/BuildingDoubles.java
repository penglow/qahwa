package java.util.stream;

final class BuildingDoubles extends Ends.ToDoubles implements DoubleStream.Builder {
    BuildingDoubles() {
        super(-1);
    }
    public void accept(double t) {
        if (a == null) Fail.state();
        super.accept(t);
    }
    public DoubleStream build() {
        if (a == null) Fail.state();
        DoubleStream s = Arrays.stream(a, 0, size);
        a = null;
        return s;
    }
}
