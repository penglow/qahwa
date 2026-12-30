// Constants with class bodies are anonymous subclasses of the enum (JLS 8.9.1).
class ConstantBodies {
    interface Named {
        String label();
    }

    enum Op implements Named {
        PLUS {
            int apply(int a, int b) {
                return a + b;
            }
            public String label() {
                return "plus";
            }
            public String toString() {
                return "+";
            }
        },
        MINUS {
            int apply(int a, int b) {
                return a - b;
            }
            public String label() {
                return "minus";
            }
            public String toString() {
                return "-";
            }
        },
        TIMES {
            int apply(int a, int b) {
                return a * b;
            }
            public String label() {
                return "times";
            }
        };

        abstract int apply(int a, int b);
    }

    public static void main(String[] args) {
        for (Op op : Op.values()) {
            System.out.println(op.name() + " ordinal=" + op.ordinal() + " text=" + op
                    + " label=" + op.label() + " apply=" + op.apply(7, 3));
        }
        System.out.println("classes " + Op.PLUS.getClass().getName() + " " + Op.MINUS.getClass().getName()
                + " " + Op.TIMES.getClass().getName());
        System.out.println("simple names " + Op.PLUS.getClass().getSimpleName() + " "
                + Op.TIMES.getClass().getSimpleName() + " " + Op.class.getSimpleName());
        System.out.println("class strings " + Op.PLUS.getClass().toString() + " " + Op.class.toString());
        System.out.println("declaring " + Op.PLUS.getDeclaringClass().getName() + " "
                + Op.PLUS.getDeclaringClass().equals(Op.class));
        System.out.println("body ancestors " + (Op.PLUS instanceof Op) + " " + (Op.PLUS instanceof Named));
        System.out.println("same instance " + (Op.PLUS == Op.valueOf("PLUS")));
        System.out.println("equals " + Op.PLUS.equals(Op.valueOf("PLUS")) + " " + Op.PLUS.equals(Op.MINUS));
        System.out.println("distinct classes " + (Op.PLUS.getClass() == Op.MINUS.getClass()));
        System.out.println("plain constant class " + (Op.TIMES.getClass() == Op.class));
        System.out.println("isEnum " + Op.class.isEnum() + " " + Op.PLUS.getClass().isEnum());
    }
}
