import java.util.*;

class EnumBodies {
    enum Op {
        PLUS {
            int apply(int a, int b) { return a + b; }
            public String toString() { return "+"; }
        },
        MINUS {
            int apply(int a, int b) { return a - b; }
        },
        TIMES {
            int apply(int a, int b) { return a * b; }
            public String toString() { return "*"; }
        };
        abstract int apply(int a, int b);
    }

    public static void main(String[] args) {
        EnumMap<Op, String> m = new EnumMap<>(Op.class);
        for (Op op : Op.values()) m.put(op, op.name() + ":" + op.apply(7, 3));
        System.out.println("map " + m + " size " + m.size());
        System.out.println("get " + m.get(Op.PLUS) + " " + m.get(Op.MINUS) + " " + m.get(Op.TIMES));
        System.out.println("contains " + m.containsKey(Op.PLUS) + " " + m.containsValue("MINUS:4"));
        System.out.println("remove " + m.remove(Op.MINUS) + " " + m);
        EnumMap<Op, String> copy = new EnumMap<>(m);
        System.out.println("copy " + copy + " eq " + copy.equals(m));
        EnumMap<Op, String> clone = copy.clone();
        clone.put(Op.MINUS, "back");
        System.out.println("clone " + clone + " original " + copy);

        EnumSet<Op> all = EnumSet.allOf(Op.class);
        System.out.println("all " + all + " size " + all.size());
        System.out.println("of " + EnumSet.of(Op.TIMES, Op.PLUS) + " range " + EnumSet.range(Op.PLUS, Op.TIMES));
        System.out.println("comp " + EnumSet.complementOf(EnumSet.of(Op.MINUS)));
        EnumSet<Op> s = EnumSet.noneOf(Op.class);
        System.out.println("add " + s.add(Op.PLUS) + " " + s.add(Op.TIMES) + " " + s + " contains " + s.contains(Op.PLUS));
        System.out.println("remove " + s.remove(Op.PLUS) + " " + s);
        System.out.println("copyOf " + EnumSet.copyOf(Arrays.asList(Op.TIMES, Op.MINUS)));
        System.out.println("valueOf " + Enum.valueOf(Op.class, "PLUS") + " " + Op.valueOf("TIMES"));
        System.out.println("same " + (Op.valueOf("PLUS") == Op.PLUS) + " " + (Enum.valueOf(Op.class, "TIMES") == Op.TIMES));
        System.out.println("declaring " + (Op.PLUS.getDeclaringClass() == Op.class) + " " + (Op.TIMES.getDeclaringClass() == Op.class));
        System.out.println("isEnum " + Op.class.isEnum() + " " + Op.PLUS.getClass().isEnum() + " " + Op.MINUS.getClass().isEnum());
        System.out.println("body constants " + Op.PLUS.getClass().getEnumConstants() + " " + Op.MINUS.getClass().getEnumConstants());
        System.out.println("ordinals " + Op.PLUS.ordinal() + " " + Op.MINUS.ordinal() + " " + Op.TIMES.ordinal());
        System.out.println("names " + Op.PLUS.name() + " " + Op.MINUS.name() + " " + Op.TIMES.name());
        System.out.println("values " + Arrays.toString(Op.values()) + " len " + Op.values().length);
        System.out.println("classes " + Op.PLUS.getClass().getName() + " " + Op.MINUS.getClass().getName() + " " + Op.class.getName());
    }
}
