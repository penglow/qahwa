package java.util.stream;

final class BuildingLongs extends Ends.ToLongs implements LongStream.Builder {
    BuildingLongs() {
        super(-1);
    }
    public void accept(long t) {
        if (a == null) Fail.state();
        super.accept(t);
    }
    public LongStream build() {
        if (a == null) Fail.state();
        LongStream s = Arrays.stream(a, 0, size);
        a = null;
        return s;
    }
}
