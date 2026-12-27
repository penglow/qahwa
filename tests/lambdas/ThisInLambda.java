/** JLS 15.8.3, 15.27.2: this and super inside lambdas and anonymous classes. */
class ThisInLambda {
    interface Src { String get(); }
    static class Base {
        String name() { return "Base"; }
        @Override public String toString() { return "Base!"; }
    }
    static class Child extends Base {
        String tag = "child";
        @Override String name() { return "Child"; }
        @Override public String toString() { return "Child(" + tag + ")"; }
        Src lambdaThis() { return () -> this.name() + "/" + super.name() + "/" + tag; }
        Src anonThis() {
            return new Src() {
                public String get() { return Child.this.name() + "/" + Child.super.name() + "/" + tag; }
            };
        }
        Src lambdaToString() { return () -> toString(); }
        Src lambdaSuperToString() { return () -> Child.super.toString(); }
        Src anonToString() {
            return new Src() {
                @Override public String toString() { return "anon"; }
                public String get() { return toString() + "/" + Child.this.toString(); }
            };
        }
        Src anonInsideLambda() {
            return () -> {
                Src a = new Src() {
                    public String get() { return "anon " + name(); }
                };
                return a.get() + " " + this.name();
            };
        }
        Src lambdaInsideAnon() {
            return new Src() {
                public String get() {
                    Src l = () -> "lambda " + name();
                    return l.get() + " " + Child.this.name();
                }
            };
        }
        Src sameCheck() {
            Src anon = new Src() {
                public String get() { return "" + (((Object) this) == Child.this); }
            };
            return () -> "" + (this == Child.this) + " " + anon.get();
        }
    }
    static class Outer {
        int x = 1;
        class Inner {
            int x = 2;
            Src lambda() { return () -> x + " " + this.x + " " + Outer.this.x; }
            Src anon() {
                return new Src() {
                    int x = 3;
                    public String get() { return x + " " + this.x + " " + Inner.this.x + " " + Outer.this.x; }
                };
            }
        }
        static class StaticNested {
            Src lambda() { return () -> "nested" + new Outer().x; }
        }
    }
    static class Both extends Base {
        String name() { return "Both"; }
        Src tricky() {
            return new Src() {
                public String get() {
                    Src lambda = () -> /* super is anonymous class's super (Object), so call Base through Both */ Both.super.name() + " " + Both.this.name();
                    return lambda.get();
                }
            };
        }
    }

    public static void main(String[] args) {
        Child c = new Child();
        System.out.println(c.lambdaThis().get());
        System.out.println(c.anonThis().get());
        System.out.println(c.lambdaToString().get());
        System.out.println(c.lambdaSuperToString().get());
        System.out.println(c.anonToString().get());
        System.out.println(c.anonInsideLambda().get());
        System.out.println(c.lambdaInsideAnon().get());
        System.out.println(c.sameCheck().get());
        Outer o = new Outer();
        Outer.Inner in = o.new Inner();
        System.out.println(in.lambda().get());
        System.out.println(in.anon().get());
        System.out.println(new Outer.StaticNested().lambda().get());
        System.out.println(new Both().tricky().get());
    }
}
