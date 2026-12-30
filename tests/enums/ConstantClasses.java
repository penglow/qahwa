// Class names and numbering for constant bodies and anonymous classes in an enum.
class ConstantClasses {
    enum Kind {
        ALPHA {
            String tag() {
                return "alpha";
            }
        },
        BETA {
            String tag() {
                return "beta";
            }
        },
        GAMMA(new Object() {
            public String toString() {
                return "argument object";
            }
        });

        Object field = new Object() {
            public String toString() {
                return "field object";
            }
        };
        final Object argument;

        Kind() {
            this.argument = null;
        }

        Kind(Object argument) {
            this.argument = argument;
            System.out.println("constructor argument " + argument.getClass().getName());
        }

        String tag() {
            return "gamma";
        }

        Object method() {
            return new Object() {
                public String toString() {
                    return "method object";
                }
            };
        }
    }

    public static void main(String[] args) {
        for (Kind k : Kind.values()) {
            System.out.println(k.name() + " class=" + k.getClass().getName() + " simple='"
                    + k.getClass().getSimpleName() + "' text=" + k.getClass().toString()
                    + " declaring=" + k.getDeclaringClass().getName() + " tag=" + k.tag());
        }
        System.out.println("ALPHA number 1 " + Kind.ALPHA.getClass().getName().endsWith("$1"));
        System.out.println("BETA number 2 " + Kind.BETA.getClass().getName().endsWith("$2"));
        System.out.println("plain constant " + (Kind.GAMMA.getClass() == Kind.class));
        System.out.println("argument class " + Kind.GAMMA.argument.getClass().getName());
        System.out.println("field class " + Kind.ALPHA.field.getClass().getName());
        System.out.println("method class " + Kind.BETA.method().getClass().getName());
        System.out.println("field text " + Kind.ALPHA.field + "; method text " + Kind.BETA.method());
        System.out.println("argument text " + Kind.GAMMA.argument);
        Object outside = new Object() { };
        System.out.println("outside class " + outside.getClass().getName());
        System.out.println("all declaring " + (Kind.ALPHA.getDeclaringClass() == Kind.class) + " "
                + (Kind.BETA.getDeclaringClass() == Kind.class) + " "
                + (Kind.GAMMA.getDeclaringClass() == Kind.class));
        System.out.println("classes equal " + (Kind.ALPHA.getClass() == Kind.BETA.getClass()));
        System.out.println("nested name parts " + Kind.class.getName() + " / " + Kind.class.getSimpleName());
    }
}
