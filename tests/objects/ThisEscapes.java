// `this` as a value, and calls in a chain.
class ThisEscapes {
    int total;
    ThisEscapes self;
    ThisEscapes() { self = this; add(1).add(2).self.add(3); }
    ThisEscapes add(int n) { total = total * 10 + n; return this; }

    public static void main(String[] args) {
        ThisEscapes x = new ThisEscapes();
        System.out.println(x.total);
        System.out.println(x.add(4) == x.self);
        System.out.println(new ThisEscapes().add(5).total);
    }
}
