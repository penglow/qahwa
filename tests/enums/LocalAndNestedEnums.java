// Local enums and enums nested in classes, interfaces, records, annotations and anonymous classes.
class LocalAndNestedEnums {
    static int shared = 42;

    class Inner {
        enum InInner {
            P,
            Q;
            int code() {
                return ordinal() + 1;
            }
        }
        int get() {
            return InInner.Q.code();
        }
    }

    record Rec(int x) {
        enum InRec {
            R1,
            R2;
        }
    }

    @interface Ann {
        enum InAnn {
            Z;
        }
    }

    class LocalHolder {
        void show() {
            enum InLocalClass {
                LC1,
                LC2;
            }
            System.out.println("local class " + InLocalClass.LC2.ordinal());
        }
    }

    static void localStatic() {
        enum Local {
            L1,
            L2;
            int fromOuter() {
                return shared;
            }
        }
        System.out.println("local static " + Local.L1.fromOuter() + " " + Local.values().length);
        for (Local l : Local.values()) {
            System.out.println("  local " + l.name() + " " + l.ordinal());
        }
    }

    void localInstance() {
        enum Local2 {
            M,
            N;
        }
        System.out.println("local instance " + Local2.M.ordinal() + " " + Local2.valueOf("N"));
    }

    static <T> void genericMethod(T value) {
        enum LocalGeneric {
            G;
        }
        System.out.println("generic " + value + " " + LocalGeneric.G.name());
    }

    public static void main(String[] args) {
        System.out.println("inner " + LocalAndNestedEnums.Inner.InInner.P + " " + new LocalAndNestedEnums().new Inner().get());
        System.out.println("record " + Rec.InRec.R1 + " " + Rec.InRec.values().length);
        System.out.println("annotation " + Ann.InAnn.Z);
        new LocalAndNestedEnums().new LocalHolder().show();
        localStatic();
        new LocalAndNestedEnums().localInstance();
        genericMethod("x");
        Object anon = new Object() {
            enum InAnon {
                AN1,
                AN2;
            }
            public String toString() {
                return "anon " + InAnon.AN1 + " " + InAnon.values().length;
            }
        };
        System.out.println(anon);
        System.out.println("shared " + shared);
    }
}
