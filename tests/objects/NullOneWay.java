// A choice whose condition can only go one way: the message names the value that is left.
class NullOneWay {
    NullOneWay self() {
        return this;
    }

    static NullOneWay pick(NullOneWay[] all, boolean p) {
        NullOneWay some = new NullOneWay();
        return ((p && false && p) ? some : !(p || true) ? some : (p ? false : false) ? some : all[1]).self();
    }

    public static void main(String[] args) {
        pick(new NullOneWay[2], true);
    }
}
