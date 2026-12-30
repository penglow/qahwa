import java.util.*;

class EnumInit {
    enum LiteralOnly { A, B; static { System.out.println("LiteralOnly init"); } }
    enum MapMade { A, B; static { System.out.println("MapMade init"); } }
    enum MapFromMap { A, B; static { System.out.println("MapFromMap init"); } }
    enum SetNone { A, B; static { System.out.println("SetNone init"); } }
    enum SetAll { A, B; static { System.out.println("SetAll init"); } }
    enum SetOf { A, B; static { System.out.println("SetOf init"); } }
    enum SetRange { A, B; static { System.out.println("SetRange init"); } }
    enum SetCopy { A, B; static { System.out.println("SetCopy init"); } }
    enum EnumValueOf { A, B; static { System.out.println("EnumValueOf init"); } }
    enum EnumConstants { A, B; static { System.out.println("EnumConstants init"); } }
    enum BodyInit {
        A { public String toString() { return "bodyA"; } },
        B;
        static { System.out.println("BodyInit init"); }
    }
    static class Plain {
        static { System.out.println("Plain init"); }
    }

    public static void main(String[] args) {
        System.out.println("start");
        System.out.println("literal " + (LiteralOnly.class != null));
        System.out.println("plain constants " + Plain.class.getEnumConstants());
        System.out.println("ints constants " + int.class.getEnumConstants());
        System.out.println("array constants " + EnumMap[].class.getEnumConstants());
        System.out.println("enummap new");
        EnumMap<MapMade, Integer> mm = new EnumMap<>(MapMade.class);
        System.out.println("enummap size " + mm.size());
        Map<MapFromMap, Integer> base = new HashMap<>();
        base.put(MapFromMap.A, 1);
        System.out.println("enummap from map " + new EnumMap<>(base));
        System.out.println("set none");
        System.out.println("none " + EnumSet.noneOf(SetNone.class));
        System.out.println("set all");
        System.out.println("all " + EnumSet.allOf(SetAll.class));
        System.out.println("set of");
        System.out.println("of " + EnumSet.of(SetOf.A));
        System.out.println("set range");
        System.out.println("range " + EnumSet.range(SetRange.A, SetRange.B));
        System.out.println("set copy");
        System.out.println("copy " + EnumSet.copyOf(Arrays.asList(SetCopy.A)));
        System.out.println("enum valueof " + Enum.valueOf(EnumValueOf.class, "A"));
        System.out.println("constants " + EnumConstants.class.getEnumConstants().length);
        System.out.println("body literal " + (BodyInit.class != null));
        System.out.println("body constants " + BodyInit.class.getEnumConstants().length);
        System.out.println("body class constants " + BodyInit.A.getClass().getEnumConstants());
        System.out.println("done");
    }
}
