import java.util.*;

public class EnumSetSizes64And128 {
    enum Empty {}
    enum E64 {
        C0, C1, C2, C3, C4, C5, C6, C7, C8, C9, C10, C11, C12, C13, C14, C15,
        C16, C17, C18, C19, C20, C21, C22, C23, C24, C25, C26, C27, C28, C29, C30, C31,
        C32, C33, C34, C35, C36, C37, C38, C39, C40, C41, C42, C43, C44, C45, C46, C47,
        C48, C49, C50, C51, C52, C53, C54, C55, C56, C57, C58, C59, C60, C61, C62, C63
    }
    enum E65 {
        C0, C1, C2, C3, C4, C5, C6, C7, C8, C9, C10, C11, C12, C13, C14, C15,
        C16, C17, C18, C19, C20, C21, C22, C23, C24, C25, C26, C27, C28, C29, C30, C31,
        C32, C33, C34, C35, C36, C37, C38, C39, C40, C41, C42, C43, C44, C45, C46, C47,
        C48, C49, C50, C51, C52, C53, C54, C55, C56, C57, C58, C59, C60, C61, C62, C63,
        C64
    }

    public static void main(String[] args) {
        EnumSet<Empty> eAll = EnumSet.allOf(Empty.class);
        EnumSet<Empty> eNone = EnumSet.noneOf(Empty.class);
        System.out.println("empty=" + eAll.size() + "," + eNone.size() + "," + eAll.equals(eNone));
        System.out.println("emptyComp=" + EnumSet.complementOf(eAll).size());

        EnumSet<E64> s64 = EnumSet.allOf(E64.class);
        System.out.println("s64=" + s64.size() + " has0=" + s64.contains(E64.C0) + " has63=" + s64.contains(E64.C63));
        s64.remove(E64.C63);
        System.out.println("s64comp=" + EnumSet.complementOf(s64));
        EnumSet<E64> r64 = EnumSet.range(E64.C60, E64.C63);
        System.out.println("r64=" + r64 + " size=" + r64.size());

        EnumSet<E65> s65 = EnumSet.allOf(E65.class);
        System.out.println("s65=" + s65.size() + " has63=" + s65.contains(E65.C63) + " has64=" + s65.contains(E65.C64));
        EnumSet<E65> r65 = EnumSet.range(E65.C62, E65.C64);
        System.out.println("r65=" + r65 + " size=" + r65.size());
        EnumSet<E65> comp65 = EnumSet.complementOf(r65);
        System.out.println("comp65=" + comp65.size() + " has0=" + comp65.contains(E65.C0) + " has64=" + comp65.contains(E65.C64));
        EnumSet<E65> cl65 = s65.clone();
        cl65.remove(E65.C64);
        System.out.println("cl65=" + cl65.size() + " orig65=" + s65.size());
        EnumSet<E65> of65 = EnumSet.of(E65.C0, E65.C31, E65.C32, E65.C63, E65.C64);
        System.out.println("of65=" + of65 + " comp=" + EnumSet.complementOf(of65).size());
        System.out.println("eqDiffEmpty=" + (eNone.equals(EnumSet.noneOf(E64.class))));
    }
}
