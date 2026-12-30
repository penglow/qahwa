package qahwa;

// Tables and answers that java.util.regex needs: categories, scripts, blocks, properties, names,
// canonical decompositions and compositions. Bytes in RegexData are Latin-1. A table is read when
// a pattern first asks for that kind of property.
class RegexTables {
    static final int UNKNOWN = 170;
    static Chars src;
    static int srcAt;

    static void open(String table) {
        src = table.text();
        srcAt = 0;
    }

    static int rd() {
        return Mem.get(src, srcAt++) & 255;
    }

    static int var() {
        int x = 0, sh = 0;
        while (true) {
            int b = rd();
            x |= (b & 127) << sh;
            if ((b & 128) == 0) return x;
            sh += 7;
        }
    }

    static int zig() {
        int v = var();
        return (v & 1) != 0 ? -(v >> 1) - 1 : v >> 1;
    }

    static int search(int[] starts, int n, int cp) {
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (starts[mid] <= cp) lo = mid + 1;
            else hi = mid - 1;
        }
        return hi;
    }

    static int[] catStart, catLen, catVal;

    static void loadCat() {
        open(RegexData.CAT);
        int n = var();
        int[] s = new int[n], l = new int[n], v = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            s[i] = at;
            at += l[i] = var();
        }
        for (int i = 0; i < n; i++) v[i] = rd();
        catLen = l;
        catVal = v;
        catStart = s;
    }

    static int category(int cp) {
        if (catStart == null) loadCat();
        return catVal[search(catStart, catStart.length, cp)];
    }

    static int[] scrStart, scrLen, scrVal;

    static void loadScr() {
        open(RegexData.SCR);
        int n = var();
        int[] s = new int[n], l = new int[n], v = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            s[i] = at;
            at += l[i] = var();
        }
        for (int i = 0; i < n; i++) v[i] = var();
        scrLen = l;
        scrVal = v;
        scrStart = s;
    }

    static int script(int cp) {
        if (category(cp) == 0) return UNKNOWN;
        if (scrStart == null) loadScr();
        return scrVal[search(scrStart, scrStart.length, cp)];
    }

    static int[] blkStart, blkLen;

    static void loadBlk() {
        open(RegexData.BLK);
        int n = var();
        int[] len = new int[n];
        for (int i = 0; i < n; i++) len[i] = var() << 4;
        int gn = var();
        int[] gAt = new int[gn], gLen = new int[gn];
        int prev = 0;
        for (int i = 0; i < gn; i++) {
            prev += var();
            gAt[i] = prev;
            gLen[i] = var() << 4;
        }
        int[] start = new int[n];
        int at = 0, gi = 0;
        for (int i = 0; i < n; i++) {
            if (gi < gn && gAt[gi] == i) at += gLen[gi++];
            start[i] = at;
            at += len[i];
        }
        blkLen = len;
        blkStart = start;
    }

    static int block(int cp) {
        if (blkStart == null) loadBlk();
        int i = search(blkStart, blkStart.length, cp);
        if (i < 0 || cp >= blkStart[i] + blkLen[i]) return -1;
        return i;
    }

    static int[] propStart, propEnd, propAt, propN;

    static void loadProps() {
        open(RegexData.PROPS);
        int n = var();
        propAt = new int[n];
        propN = new int[n];
        int total = 0;
        for (int p = 0; p < n; p++) {
            propAt[p] = total;
            propN[p] = var();
            total += propN[p];
        }
        propStart = new int[total];
        propEnd = new int[total];
        int k = 0;
        for (int p = 0; p < n; p++) {
            int at = 0;
            for (int i = 0; i < propN[p]; i++) {
                at += var();
                propStart[k + i] = at;
            }
            for (int i = 0; i < propN[p]; i++) {
                int len = var();
                propEnd[k + i] = propStart[k + i] + len;
            }
            k += propN[p];
        }
    }

    static boolean inProp(int p, int cp) {
        if (propStart == null) loadProps();
        int off = propAt[p], n = propN[p];
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            int i = off + mid;
            if (cp < propStart[i]) hi = mid - 1;
            else if (cp >= propEnd[i]) lo = mid + 1;
            else return true;
        }
        return false;
    }

    static int[] mirStart, mirEnd;

    static void loadMir() {
        open(RegexData.MIR);
        int n = var();
        mirStart = new int[n];
        mirEnd = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            at += var();
            mirStart[i] = at;
        }
        for (int i = 0; i < n; i++) mirEnd[i] = mirStart[i] + var();
    }

    static boolean mirrored(int cp) {
        if (mirStart == null) loadMir();
        int lo = 0, hi = mirStart.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (cp < mirStart[mid]) hi = mid - 1;
            else if (cp >= mirEnd[mid]) lo = mid + 1;
            else return true;
        }
        return false;
    }

    static boolean binary(int id, int cp) {
        switch (id) {
            case 0: return inProp(0, cp);
            case 1: return Character.isAlphabetic(cp);
            case 2: return Character.isLetter(cp);
            case 3: return Character.isLowerCase(cp);
            case 4: return Character.isUpperCase(cp);
            case 5: return category(cp) == 3;
            case 6: { int t = category(cp); return t >= 20 && t <= 24; }
            case 7: return category(cp) == 15;
            case 8: return inProp(1, cp);
            case 9: return Character.isDigit(cp);
            case 10: return inProp(2, cp);
            case 11: return inProp(3, cp);
            case 12: return inProp(4, cp);
            case 13: return category(cp) != 0;
            case 14: return inProp(5, cp);
            case 15: return inProp(6, cp);
            case 16: return inProp(7, cp);
            case 17: return inProp(8, cp);
            case 18: return inProp(9, cp);
            default: return inProp(10, cp);
        }
    }

    static boolean javaProp(int id, int cp) {
        int t = -1;
        switch (id) {
            case 0: return Character.isLowerCase(cp);
            case 1: return Character.isUpperCase(cp);
            case 2: return category(cp) == 3;
            case 3: return Character.isDigit(cp);
            case 4: return category(cp) != 0;
            case 5: return Character.isLetter(cp);
            case 6: return Character.isLetterOrDigit(cp);
            case 7: t = category(cp); return t >= 1 && t <= 5 || t == 10 || t == 23 || t == 26;
            case 8: t = category(cp); return t >= 1 && t <= 5 || t == 10 || t == 23 || t == 26 || t == 6 || t == 8 || t == 9 || ignorable(cp);
            case 9: t = category(cp); return t >= 1 && t <= 5 || t == 10 || cp == 0x1885 || cp == 0x1886 || cp == 0x2118 || cp == 0x212E || cp == 0x309B || cp == 0x309C;
            case 10: return javaProp(9, cp) || (t = category(cp)) >= 22 || t == 6 || t == 8 || t == 9 || t == 23 || ignorable(cp) || cp == 0xB7 || cp == 0x387
                || cp >= 0x1369 && cp <= 0x1371 || cp == 0x19DA || cp == 0x2118 || cp == 0x212E || cp >= 0x309B && cp <= 0x309C || cp == 0x30FB || cp == 0xFF65;
            case 11: return ignorable(cp);
            case 12: return cp <= 31 || cp >= 127 && cp <= 159;
            case 13: return mirrored(cp);
            case 14: return Character.isWhitespace(cp);
            case 15: return Character.isSpaceChar(cp);
            case 16: return Character.isAlphabetic(cp);
            default: return inProp(0, cp);
        }
    }

    static boolean ignorable(int cp) {
        return cp <= 8 || cp >= 0xE && cp <= 0x1B || cp >= 0x7F && cp <= 0x9F || category(cp) == 16;
    }

    static boolean posix(int id, int cp, boolean uni) {
        if (!uni) {
            switch (id) {
                case 0: return cp >= 'a' && cp <= 'z';
                case 1: return cp >= 'A' && cp <= 'Z';
                case 2: return cp <= 127;
                case 3: return cp >= 'a' && cp <= 'z' || cp >= 'A' && cp <= 'Z';
                case 4: return cp >= '0' && cp <= '9';
                case 5: return cp >= 'a' && cp <= 'z' || cp >= 'A' && cp <= 'Z' || cp >= '0' && cp <= '9';
                case 6: return cp >= 33 && cp <= 126 && !(cp >= '0' && cp <= '9' || cp >= 'a' && cp <= 'z' || cp >= 'A' && cp <= 'Z');
                case 7: return cp >= 33 && cp <= 126;
                case 8: return cp >= 32 && cp <= 126;
                case 9: return cp == ' ' || cp == '\t';
                case 10: return cp <= 31 || cp == 127;
                case 11: return cp >= '0' && cp <= '9' || cp >= 'a' && cp <= 'f' || cp >= 'A' && cp <= 'F';
                default: return cp == ' ' || cp >= 9 && cp <= 13;
            }
        }
        switch (id) {
            case 0: return Character.isLowerCase(cp);
            case 1: return Character.isUpperCase(cp);
            case 2: return cp <= 127;
            case 3: return Character.isAlphabetic(cp);
            case 4: return Character.isDigit(cp);
            case 5: return Character.isAlphabetic(cp) || Character.isDigit(cp);
            case 6: { int t = category(cp); return t >= 20 && t <= 24; }
            case 7: { int t = category(cp); return !inProp(1, cp) && t != 15 && t != 19 && t != 0; }
            case 8: return posix(7, cp, true) || posix(9, cp, true);
            case 9: { int t = category(cp); return inProp(1, cp) && t != 13 && t != 14 && cp != 10 && cp != 11 && cp != 12 && cp != 13 && cp != 0x85; }
            case 10: return category(cp) == 15;
            case 11: return category(cp) == 9 || inProp(2, cp);
            default: return inProp(1, cp);
        }
    }

    static int foldName(String name, char[] in) {
        int n = 0;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == ' ' || c == '_' || c == '-') continue;
            if (c >= 'a' && c <= 'z') c -= 32;
            in[n++] = c;
        }
        return n;
    }

    static boolean sameFolded(int at, int l, char[] in, int inLen) {
        int i = 0;
        for (int k = 0; k < l; k++) {
            int c = Mem.get(src, at + k) & 255;
            if (c == ' ' || c == '_' || c == '-') continue;
            if (i >= inLen || in[i++] != c) return false;
        }
        return i == inLen;
    }

    static int scriptId(String name) {
        char[] in = new char[name.length()];
        int inLen = foldName(name, in);
        open(RegexData.SNAMES);
        int n = var();
        for (int id = 0; id < n; id++) {
            int l = var(), at = srcAt;
            srcAt += l;
            if (sameFolded(at, l, in, inLen)) return id;
        }
        int m = var();
        for (int i = 0; i < m; i++) {
            int id = var();
            if (sameFolded(srcAt, 4, in, inLen)) return id;
            srcAt += 4;
        }
        return -1;
    }

    static int blockId(String name) {
        char[] in = new char[name.length()];
        int inLen = foldName(name, in);
        open(RegexData.BNAMES);
        int n = var();
        for (int id = 0; id < n; id++) {
            int l = var(), at = srcAt;
            srcAt += l;
            if (sameFolded(at, l, in, inLen) && derivedOk(id, name)) return id;
        }
        open(RegexData.BEXTRA);
        int m = var();
        for (int i = 0; i < m; i++) {
            int id = var(), l = var();
            if (sameFolded(srcAt, l, in, inLen)) return id;
            srcAt += l;
        }
        return -1;
    }

    // The underscore form of three official names is refused; the extra aliases stand in for them.
    static boolean derivedOk(int id, String name) {
        boolean under = false;
        for (int i = 0; i < name.length(); i++) if (name.charAt(i) == '_') under = true;
        if (!under) return true;
        int b = Mem.get(RegexData.BD.text(), id >> 3) & 255;
        return (b >> (id & 7) & 1) != 0;
    }

    static int[] cccCp, cccRank;

    static void loadCcc() {
        open(RegexData.CCC);
        int n = var();
        cccCp = new int[n];
        cccRank = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            at += var();
            cccCp[i] = at;
        }
        for (int i = 0; i < n; i++) cccRank[i] = rd();
    }

    static int ccc(int cp) {
        if (cccCp == null) loadCcc();
        int i = search(cccCp, cccCp.length, cp);
        return i >= 0 && cccCp[i] == cp ? cccRank[i] : 0;
    }

    static int[] nfd1Cp, nfd1To;

    static void loadNfd1() {
        open(RegexData.NFD1);
        int n = var();
        nfd1Cp = new int[n];
        nfd1To = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            at += var();
            nfd1Cp[i] = at;
        }
        int to = 0;
        for (int i = 0; i < n; i++) {
            to += zig();
            nfd1To[i] = to;
        }
    }

    static int[] nfd2Cp, nfd2Off, nfd2Len, nfd2Data;

    static void loadNfd2() {
        open(RegexData.NFD2);
        int n = var();
        nfd2Cp = new int[n];
        nfd2Len = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            at += var();
            nfd2Cp[i] = at;
        }
        int total = 0;
        for (int i = 0; i < n; i++) {
            nfd2Len[i] = rd() + 1;
            total += nfd2Len[i];
        }
        int basesN = var();
        int[] bases = new int[basesN];
        for (int i = 0; i < basesN; i++) bases[i] = (i == 0 ? 0 : bases[i - 1]) + var();
        int prev = 0;
        int[] baseOf = new int[n];
        for (int i = 0; i < n; i++) {
            prev += zig();
            baseOf[i] = bases[prev];
        }
        int marksN = var();
        int[] marks = new int[marksN];
        for (int i = 0; i < marksN; i++) marks[i] = (i == 0 ? 0 : marks[i - 1]) + var();
        nfd2Data = new int[total];
        nfd2Off = new int[n];
        int k = 0;
        for (int i = 0; i < n; i++) {
            nfd2Off[i] = k;
            nfd2Data[k++] = baseOf[i];
            int len = nfd2Len[i];
            for (int j = 1; j < len; j++) nfd2Data[k++] = marks[var()];
        }
    }

    static int findNfd2(int cp) {
        if (nfd2Cp == null) loadNfd2();
        int lo = 0, hi = nfd2Cp.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (nfd2Cp[mid] < cp) lo = mid + 1;
            else if (nfd2Cp[mid] > cp) hi = mid - 1;
            else return mid;
        }
        return -1;
    }

    static int decompose(int cp, int[] out, int at) {
        if (cp >= 0xAC00 && cp <= 0xD7A3) {
            int s = cp - 0xAC00;
            out[at] = 0x1100 + s / 588;
            out[at + 1] = 0x1161 + s % 588 / 28;
            int t = s % 28;
            if (t == 0) return 2;
            out[at + 2] = 0x11A7 + t;
            return 3;
        }
        if (nfd2Cp == null) loadNfd2();
        int i = findNfd2(cp);
        if (i >= 0) {
            int len = nfd2Len[i], off = nfd2Off[i];
            for (int k = 0; k < len; k++) out[at + k] = nfd2Data[off + k];
            return len;
        }
        if (nfd1Cp == null) loadNfd1();
        int lo = 0, hi = nfd1Cp.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (nfd1Cp[mid] < cp) lo = mid + 1;
            else if (nfd1Cp[mid] > cp) hi = mid - 1;
            else { out[at] = nfd1To[mid]; return 1; }
        }
        out[at] = cp;
        return 1;
    }

    static long[] compKey;
    static int[] compVal;
    static int compMask;
    static int[] excl;

    static int mix(long k) {
        k ^= k >>> 33;
        k *= 0xff51afd7ed558ccdL;
        k ^= k >>> 33;
        return (int) k;
    }

    static void loadExcl() {
        open(RegexData.EXCL);
        int n = var();
        excl = new int[n];
        int at = 0;
        for (int i = 0; i < n; i++) {
            at += var();
            excl[i] = at;
        }
    }

    static boolean excluded(int cp) {
        if (excl == null) loadExcl();
        int lo = 0, hi = excl.length - 1;
        while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (excl[mid] < cp) lo = mid + 1;
            else if (excl[mid] > cp) hi = mid - 1;
            else return true;
        }
        return false;
    }

    static void loadComp() {
        if (nfd2Cp == null) loadNfd2();
        int n = nfd2Cp.length;
        int cap = 4;
        while (cap < n * 4) cap <<= 1;
        long[] keys = new long[cap];
        int[] vals = new int[cap];
        for (int i = 0; i < cap; i++) keys[i] = -1;
        int mask = cap - 1;
        for (int i = 0; i < n; i++) {
            if (nfd2Len[i] != 2 || excluded(nfd2Cp[i])) continue;
            int off = nfd2Off[i];
            long key = ((long) nfd2Data[off] << 21) | nfd2Data[off + 1];
            int p = mix(key) & mask;
            while (keys[p] != -1) p = p + 1 & mask;
            keys[p] = key;
            vals[p] = nfd2Cp[i];
        }
        compKey = keys;
        compVal = vals;
        compMask = mask;
    }

    static int compose(int a, int b) {
        if (a >= 0x1100 && a <= 0x1112 && b >= 0x1161 && b <= 0x1175)
            return 0xAC00 + ((a - 0x1100) * 21 + b - 0x1161) * 28;
        if (a >= 0xAC00 && a <= 0xD7A3 && (a - 0xAC00) % 28 == 0 && b >= 0x11A8 && b <= 0x11C2)
            return a + b - 0x11A7;
        if (compKey == null) loadComp();
        long key = ((long) a << 21) | b;
        int p = mix(key) & compMask;
        while (compKey[p] != -1) {
            if (compKey[p] == key) return compVal[p];
            p = p + 1 & compMask;
        }
        return -1;
    }
}
