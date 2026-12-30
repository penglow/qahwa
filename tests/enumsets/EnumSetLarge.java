import java.util.*;
import java.util.stream.*;

class EnumSetLarge {
    enum One { A }
    enum SixtyFour {
        C00,C01,C02,C03,C04,C05,C06,C07,C08,C09,C10,C11,C12,C13,C14,C15,
        C16,C17,C18,C19,C20,C21,C22,C23,C24,C25,C26,C27,C28,C29,C30,C31,
        C32,C33,C34,C35,C36,C37,C38,C39,C40,C41,C42,C43,C44,C45,C46,C47,
        C48,C49,C50,C51,C52,C53,C54,C55,C56,C57,C58,C59,C60,C61,C62,C63
    }
    enum SixtyFive {
        C00,C01,C02,C03,C04,C05,C06,C07,C08,C09,C10,C11,C12,C13,C14,C15,
        C16,C17,C18,C19,C20,C21,C22,C23,C24,C25,C26,C27,C28,C29,C30,C31,
        C32,C33,C34,C35,C36,C37,C38,C39,C40,C41,C42,C43,C44,C45,C46,C47,
        C48,C49,C50,C51,C52,C53,C54,C55,C56,C57,C58,C59,C60,C61,C62,C63,C64
    }
    enum OneThirty {
        C000,C001,C002,C003,C004,C005,C006,C007,C008,C009,C010,C011,C012,C013,C014,C015,
        C016,C017,C018,C019,C020,C021,C022,C023,C024,C025,C026,C027,C028,C029,C030,C031,
        C032,C033,C034,C035,C036,C037,C038,C039,C040,C041,C042,C043,C044,C045,C046,C047,
        C048,C049,C050,C051,C052,C053,C054,C055,C056,C057,C058,C059,C060,C061,C062,C063,
        C064,C065,C066,C067,C068,C069,C070,C071,C072,C073,C074,C075,C076,C077,C078,C079,
        C080,C081,C082,C083,C084,C085,C086,C087,C088,C089,C090,C091,C092,C093,C094,C095,
        C096,C097,C098,C099,C100,C101,C102,C103,C104,C105,C106,C107,C108,C109,C110,C111,
        C112,C113,C114,C115,C116,C117,C118,C119,C120,C121,C122,C123,C124,C125,C126,C127,
        C128,C129
    }

    static <E extends Enum<E>> void report(String label, EnumSet<E> s) {
        E first = s.isEmpty() ? null : s.iterator().next();
        E last = null;
        for (E e : s) last = e;
        System.out.println(label + ": size=" + s.size() + " first=" + first + " last=" + last + " empty=" + s.isEmpty());
    }

    public static void main(String[] args) {
        report("one none", EnumSet.noneOf(One.class));
        report("one all", EnumSet.allOf(One.class));
        report("64 none", EnumSet.noneOf(SixtyFour.class));
        report("64 all", EnumSet.allOf(SixtyFour.class));
        report("65 none", EnumSet.noneOf(SixtyFive.class));
        report("65 all", EnumSet.allOf(SixtyFive.class));
        report("130 none", EnumSet.noneOf(OneThirty.class));
        report("130 all", EnumSet.allOf(OneThirty.class));

        System.out.println("64 class " + EnumSet.allOf(SixtyFour.class).getClass().getName() + " class " + EnumSet.noneOf(One.class).getClass().getName());
        System.out.println("64 boundaries " + EnumSet.allOf(SixtyFour.class).contains(SixtyFour.C00) + " " + EnumSet.allOf(SixtyFour.class).contains(SixtyFour.C63));
        System.out.println("65 boundaries " + EnumSet.allOf(SixtyFive.class).contains(SixtyFive.C00) + " " + EnumSet.allOf(SixtyFive.class).contains(SixtyFive.C63) + " " + EnumSet.allOf(SixtyFive.class).contains(SixtyFive.C64));
        System.out.println("130 boundaries " + EnumSet.allOf(OneThirty.class).contains(OneThirty.C000) + " " + EnumSet.allOf(OneThirty.class).contains(OneThirty.C063) + " " + EnumSet.allOf(OneThirty.class).contains(OneThirty.C064) + " " + EnumSet.allOf(OneThirty.class).contains(OneThirty.C129));

        EnumSet<SixtyFive> s65 = EnumSet.of(SixtyFive.C64, SixtyFive.C00, SixtyFive.C63);
        System.out.println("65 of " + s65);
        System.out.println("65 range " + EnumSet.range(SixtyFive.C62, SixtyFive.C64));
        System.out.println("65 range size " + EnumSet.range(SixtyFive.C00, SixtyFive.C64).size());
        System.out.println("65 huge range " + EnumSet.range(SixtyFive.C00, SixtyFive.C64).equals(EnumSet.allOf(SixtyFive.class)));
        EnumSet<OneThirty> s130 = EnumSet.range(OneThirty.C062, OneThirty.C066);
        System.out.println("130 range " + s130 + " size " + s130.size());
        System.out.println("130 range eq " + s130.equals(EnumSet.of(OneThirty.C062, OneThirty.C063, OneThirty.C064, OneThirty.C065, OneThirty.C066)));
        System.out.println("130 complement size " + EnumSet.complementOf(s130).size() + " contains " + EnumSet.complementOf(s130).contains(OneThirty.C000) + " " + EnumSet.complementOf(s130).contains(OneThirty.C064) + " " + EnumSet.complementOf(s130).contains(OneThirty.C129));
        EnumSet<OneThirty> big = EnumSet.of(OneThirty.C000, OneThirty.C063, OneThirty.C064, OneThirty.C128, OneThirty.C129);
        System.out.println("130 add/remove " + big.add(OneThirty.C065) + " " + big.add(OneThirty.C000) + " " + big.remove(OneThirty.C063) + " " + big.remove(OneThirty.C000) + " " + big);
        big.addAll(EnumSet.of(OneThirty.C001, OneThirty.C127));
        big.removeAll(EnumSet.of(OneThirty.C064, OneThirty.C128));
        big.retainAll(EnumSet.of(OneThirty.C001, OneThirty.C065, OneThirty.C127, OneThirty.C129));
        System.out.println("130 bulk " + big + " containsAll " + big.containsAll(EnumSet.of(OneThirty.C001, OneThirty.C065)));
        EnumSet<OneThirty> copy = EnumSet.copyOf(EnumSet.range(OneThirty.C060, OneThirty.C070));
        System.out.println("130 copy " + copy + " clone " + copy.clone().equals(copy));
        System.out.println("130 copy list " + EnumSet.copyOf(Arrays.asList(OneThirty.C064, OneThirty.C000, OneThirty.C129, OneThirty.C064)));
        System.out.println("130 stream " + EnumSet.range(OneThirty.C125, OneThirty.C129).stream().mapToInt(e -> e.ordinal()).sum() + " " + EnumSet.range(OneThirty.C060, OneThirty.C070).stream().count());
        System.out.println("65 clear add " + clearThenAdd());
        EnumSet<OneThirty> iter = EnumSet.range(OneThirty.C062, OneThirty.C068);
        Iterator<OneThirty> it = iter.iterator();
        while (it.hasNext()) {
            OneThirty e = it.next();
            System.out.print(e.ordinal() + " ");
            if (e == OneThirty.C063) iter.add(OneThirty.C067);
            if (e == OneThirty.C064) it.remove();
        }
        System.out.println("after " + iter);
        EnumSet<SixtyFour> c64 = EnumSet.allOf(SixtyFour.class);
        c64.remove(SixtyFour.C63);
        c64.add(SixtyFour.C63);
        System.out.println("64 last " + c64);
        System.out.println("toArray " + EnumSet.of(SixtyFive.C00, SixtyFive.C64).toArray().length + " " +(Arrays.toString(EnumSet.of(SixtyFive.C00, SixtyFive.C64).toArray(new SixtyFive[0]))));
    }

    static EnumSet<SixtyFive> clearThenAdd() {
        EnumSet<SixtyFive> s = EnumSet.allOf(SixtyFive.class);
        s.clear();
        s.add(SixtyFive.C64);
        s.add(SixtyFive.C00);
        return s;
    }
}
