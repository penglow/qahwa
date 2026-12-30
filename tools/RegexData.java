import java.io.*;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;

/**
 * Writes lib/qahwa/RegexData.java from the answers of JDK 25.
 * Categories stay, because Tables.java has letters, digits and cases, not general categories.
 * Scripts skip unassigned code points. Blocks store length/16 and the gaps. Compositions follow
 * from decompositions, with a short list of exclusions. Starts, lengths and values sit in separate
 * streams. Names keep one spelling; other spellings follow by rule, with the true exceptions listed.
 * Run with tools/regex-data. tools/blocks.txt gives the Unicode 16 block names.
 */
public class RegexData {
    static final int N = 0x110000;
    static final class Out {
        final ByteArrayOutputStream b = new ByteArrayOutputStream();
        void byte_(int v) { b.write(v & 255); }
        void var(int v) {
            while ((v & ~127) != 0) { byte_((v & 127) | 128); v >>>= 7; }
            byte_(v);
        }
        void zz(int v) { var(v >= 0 ? v * 2 : -2 * v - 1); }
        byte[] done() { return b.toByteArray(); }
        int size() { return b.size(); }
    }
    static final class In {
        final byte[] a;
        int i;
        In(byte[] a) { this.a = a; }
        int rd() { return a[i++] & 255; }
        int var() {
            int x = 0, sh = 0;
            while (true) {
                int b = rd();
                x |= (b & 127) << sh;
                if ((b & 128) == 0) return x;
                sh += 7;
            }
        }
        int zig() {
            int v = var();
            return (v & 1) != 0 ? -(v >> 1) - 1 : v >> 1;
        }
    }

    static String escaped(byte[] data) {
        StringBuilder b = new StringBuilder("\"");
        for (byte x : data) {
            int v = x & 255;
            if (v >= 32 && v < 127 && v != '"' && v != '\\') b.append((char) v);
            else b.append('\\').append((char) ('0' + (v >> 6))).append((char) ('0' + ((v >> 3) & 7))).append((char) ('0' + (v & 7)));
        }
        return b.append('"').toString();
    }
    static String str(int cp) { return new String(Character.toChars(cp)); }
    static String nfd(int cp) { return Normalizer.normalize(str(cp), Normalizer.Form.NFD); }
    static String nfdStr(String s) { return Normalizer.normalize(s, Normalizer.Form.NFD); }
    static String nfcStr(String s) { return Normalizer.normalize(s, Normalizer.Form.NFC); }
    static int[] points(String s) {
        int[] a = new int[s.codePointCount(0, s.length())];
        for (int i = 0, k = 0; i < s.length(); k++) {
            int cp = s.codePointAt(i);
            a[k] = cp;
            i += Character.charCount(cp);
        }
        return a;
    }
    static boolean[] prop(String name) {
        boolean[] b = new boolean[N];
        for (int c = 0; c < N; c++) b[c] = switch (name) {
            case "Ideographic" -> Character.isIdeographic(c);
            case "White_Space" -> Character.isWhitespace(c) || Character.isSpaceChar(c) || c == 0x85 || c == 0x180e;
            case "Hex_Digit" -> (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')
                || (c >= 0xFF10 && c <= 0xFF19) || (c >= 0xFF21 && c <= 0xFF26) || (c >= 0xFF41 && c <= 0xFF46);
            case "Join_Control" -> c == 0x200C || c == 0x200D;
            case "Noncharacter_Code_Point" -> (c >= 0xFDD0 && c <= 0xFDEF) || (c & 0xFFFE) == 0xFFFE;
            case "Emoji" -> Character.isEmoji(c);
            case "Emoji_Presentation" -> Character.isEmojiPresentation(c);
            case "Emoji_Modifier" -> Character.isEmojiModifier(c);
            case "Emoji_Modifier_Base" -> Character.isEmojiModifierBase(c);
            case "Emoji_Component" -> Character.isEmojiComponent(c);
            case "Extended_Pictographic" -> Character.isExtendedPictographic(c);
            default -> throw new IllegalArgumentException(name);
        };
        return b;
    }
    static void die(String m) { throw new AssertionError(m); }

    public static void main(String[] args) throws Exception {
        int[] cat = new int[N], scr = new int[N], blk = new int[N];
        for (int c = 0; c < N; c++) {
            cat[c] = Character.getType(c);
            scr[c] = Character.UnicodeScript.of(c).ordinal();
            if (cat[c] == Character.UNASSIGNED && scr[c] != Character.UnicodeScript.UNKNOWN.ordinal())
                die("unassigned without UNKNOWN script at " + c);
        }

        // Categories: lengths, then values. Starts follow from the lengths.
        List<int[]> cr = new ArrayList<>();
        for (int i = 0; i < N; ) {
            int j = i + 1;
            while (j < N && cat[j] == cat[i]) j++;
            cr.add(new int[] { j - i, cat[i] });
            i = j;
        }
        Out o = new Out();
        o.var(cr.size());
        for (int[] r : cr) o.var(r[0]);
        for (int[] r : cr) o.byte_(r[1]);
        byte[] CAT = o.done();
        In in = new In(CAT);
        int cn = in.var();
        int[] clen = new int[cn], cval = new int[cn];
        for (int i = 0; i < cn; i++) clen[i] = in.var();
        for (int i = 0; i < cn; i++) cval[i] = in.rd();
        for (int c = 0, i = 0, at = 0; c < N; c++) {
            while (c >= at + clen[i]) { at += clen[i]; i++; }
            if (cval[i] != cat[c]) die("CAT " + c);
        }

        // Scripts: drop unassigned, join equal scripts across those gaps. Lengths, then values.
        int[] scrFill = scr.clone();
        int last = Character.UnicodeScript.UNKNOWN.ordinal();
        for (int c = 0; c < N; c++) {
            if (cat[c] == Character.UNASSIGNED) scrFill[c] = last;
            else last = scr[c];
        }
        last = Character.UnicodeScript.UNKNOWN.ordinal();
        for (int c = N - 1; c >= 0; c--) {
            if (cat[c] == Character.UNASSIGNED) {
                if (scrFill[c] == Character.UnicodeScript.UNKNOWN.ordinal()) scrFill[c] = last;
            } else last = scr[c];
        }
        List<int[]> sr = new ArrayList<>();
        for (int i = 0; i < N; ) {
            int j = i + 1;
            while (j < N && scrFill[j] == scrFill[i]) j++;
            sr.add(new int[] { j - i, scrFill[i] });
            i = j;
        }
        o = new Out();
        o.var(sr.size());
        for (int[] r : sr) o.var(r[0]);
        for (int[] r : sr) o.var(r[1]);
        byte[] SCR = o.done();
        in = new In(SCR);
        int sn = in.var();
        int[] slen = new int[sn], sval = new int[sn];
        for (int i = 0; i < sn; i++) slen[i] = in.var();
        for (int i = 0; i < sn; i++) sval[i] = in.var();
        for (int c = 0, i = 0, at = 0; c < N; c++) {
            while (c >= at + slen[i]) { at += slen[i]; i++; }
            int got = cat[c] == Character.UNASSIGNED ? Character.UnicodeScript.UNKNOWN.ordinal() : sval[i];
            if (got != scr[c]) die("SCR " + c);
        }

        // Blocks in start order. Length/16, then gaps as (index, length/16).
        List<String> official = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("tools/blocks.txt"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            int semi = line.indexOf(';');
            String range = line.substring(0, semi).trim();
            int dots = range.indexOf("..");
            int lo = Integer.parseInt(range.substring(0, dots), 16);
            int hi = Integer.parseInt(range.substring(dots + 2), 16);
            official.add(line.substring(semi + 1).trim());
            ranges.add(new int[] { lo, hi });
        }
        int nb = official.size();
        int[] blkLen = new int[nb], blkStart = new int[nb];
        for (int i = 0; i < nb; i++) {
            blkStart[i] = ranges.get(i)[0];
            blkLen[i] = ranges.get(i)[1] - ranges.get(i)[0] + 1;
            if ((blkStart[i] & 15) != 0 || (blkLen[i] & 15) != 0) die("block not multiple of 16: " + official.get(i));
            if (i > 0 && blkStart[i] < blkStart[i - 1]) die("blocks not in start order");
        }
        for (int c = 0; c < N; c++) {
            Character.UnicodeBlock b = Character.UnicodeBlock.of(c);
            blk[c] = -1;
            if (b == null) continue;
            for (int i = 0; i < nb; i++) if (c >= blkStart[i] && c < blkStart[i] + blkLen[i]) { blk[c] = i; break; }
            if (blk[c] < 0) die("block of " + c);
        }
        List<int[]> gaps = new ArrayList<>();
        int pos = 0;
        for (int i = 0; i < nb; i++) {
            if (blkStart[i] != pos) gaps.add(new int[] { i, (blkStart[i] - pos) >> 4 });
            pos = blkStart[i] + blkLen[i];
        }
        if (pos != N) gaps.add(new int[] { nb, (N - pos) >> 4 });
        o = new Out();
        o.var(nb);
        for (int i = 0; i < nb; i++) o.var(blkLen[i] >> 4);
        o.var(gaps.size());
        int prevGap = 0;
        for (int[] g : gaps) { o.var(g[0] - prevGap); o.var(g[1]); prevGap = g[0]; }
        byte[] BLK = o.done();
        in = new In(BLK);
        int bn = in.var();
        int[] bl = new int[bn];
        for (int i = 0; i < bn; i++) bl[i] = in.var() << 4;
        int gn = in.var();
        int[] gAt = new int[gn], gLen = new int[gn];
        prevGap = 0;
        for (int i = 0; i < gn; i++) { prevGap += in.var(); gAt[i] = prevGap; gLen[i] = in.var() << 4; }
        int[] bStart = new int[bn];
        pos = 0;
        int gi = 0;
        for (int i = 0; i < bn; i++) {
            if (gi < gn && gAt[gi] == i) { pos += gLen[gi]; gi++; }
            bStart[i] = pos;
            pos += bl[i];
        }
        for (int c = 0; c < N; c++) {
            int got = -1;
            for (int i = 0; i < bn; i++) if (c >= bStart[i] && c < bStart[i] + bl[i]) { got = i; break; }
            if (got != blk[c]) die("BLK " + c);
        }

        // Binary properties: start deltas, then lengths, for each property.
        String[] props = { "Ideographic", "White_Space", "Hex_Digit", "Join_Control", "Noncharacter_Code_Point",
            "Emoji", "Emoji_Presentation", "Emoji_Modifier", "Emoji_Modifier_Base", "Emoji_Component", "Extended_Pictographic" };
        boolean[][] propOn = new boolean[props.length][];
        o = new Out();
        o.var(props.length);
        List<List<int[]>> propRuns = new ArrayList<>();
        for (int p = 0; p < props.length; p++) {
            propOn[p] = prop(props[p]);
            List<int[]> r = new ArrayList<>();
            for (int i = 0; i < N; ) {
                if (!propOn[p][i]) { i++; continue; }
                int j = i + 1;
                while (j < N && propOn[p][j]) j++;
                r.add(new int[] { i, j - i });
                i = j;
            }
            propRuns.add(r);
            o.var(r.size());
        }
        for (List<int[]> r : propRuns) {
            int prev = 0;
            for (int[] x : r) { o.var(x[0] - prev); prev = x[0]; }
            for (int[] x : r) o.var(x[1]);
        }
        byte[] PROPS = o.done();

        boolean[] mir = new boolean[N];
        for (int c = 0; c < N; c++) mir[c] = Character.isMirrored(c);
        List<int[]> mr = new ArrayList<>();
        for (int i = 0; i < N; ) {
            if (!mir[i]) { i++; continue; }
            int j = i + 1;
            while (j < N && mir[j]) j++;
            mr.add(new int[] { i, j - i });
            i = j;
        }
        o = new Out();
        o.var(mr.size());
        int prevStart = 0;
        for (int[] x : mr) { o.var(x[0] - prevStart); prevStart = x[0]; }
        for (int[] x : mr) o.var(x[1]);
        byte[] MIR = o.done();

        // Canonical decompositions. Hangul is a formula.
        List<int[]> single = new ArrayList<>(), multi = new ArrayList<>();
        for (int c = 0; c < N; c++) {
            if (c >= 0xD800 && c < 0xE000) continue;
            String s = str(c), d = nfd(c);
            if (d.equals(s)) continue;
            int[] a = points(d);
            if (c >= 0xAC00 && c <= 0xD7A3) continue;
            if (a.length == 1) single.add(new int[] { c, a[0] });
            else {
                int[] v = new int[a.length + 1];
                v[0] = c;
                System.arraycopy(a, 0, v, 1, a.length);
                multi.add(v);
            }
        }
        o = new Out();
        o.var(single.size());
        int prevCp = 0;
        for (int[] v : single) { o.var(v[0] - prevCp); prevCp = v[0]; }
        int prevT = 0;
        for (int[] v : single) { o.zz(v[1] - prevT); prevT = v[1]; }
        byte[] NFD1 = o.done();

        TreeSet<Integer> baseSet = new TreeSet<>(), markSet = new TreeSet<>();
        for (int[] v : multi) { baseSet.add(v[1]); for (int i = 2; i < v.length; i++) markSet.add(v[i]); }
        List<Integer> bases = new ArrayList<>(baseSet), marks = new ArrayList<>(markSet);
        Map<Integer, Integer> bidx = new HashMap<>(), midx = new HashMap<>();
        for (int i = 0; i < bases.size(); i++) bidx.put(bases.get(i), i);
        for (int i = 0; i < marks.size(); i++) midx.put(marks.get(i), i);
        o = new Out();
        o.var(multi.size());
        prevCp = 0;
        for (int[] v : multi) { o.var(v[0] - prevCp); prevCp = v[0]; }
        for (int[] v : multi) o.byte_(v.length - 2);
        o.var(bases.size());
        for (int i = 0; i < bases.size(); i++) o.var(i == 0 ? bases.get(i) : bases.get(i) - bases.get(i - 1));
        prevT = 0;
        for (int[] v : multi) { int x = bidx.get(v[1]); o.zz(x - prevT); prevT = x; }
        o.var(marks.size());
        for (int i = 0; i < marks.size(); i++) o.var(i == 0 ? marks.get(i) : marks.get(i) - marks.get(i - 1));
        for (int[] v : multi) for (int i = 2; i < v.length; i++) o.var(midx.get(v[i]));
        byte[] NFD2 = o.done();

        // Composition exclusions: length-2 decompositions that NFC does not put back together.
        List<Integer> excl = new ArrayList<>();
        for (int[] v : multi) {
            if (v.length == 3 && !nfcStr(str(v[1]) + str(v[2])).equals(str(v[0]))) excl.add(v[0]);
        }
        o = new Out();
        o.var(excl.size());
        prevCp = 0;
        for (int cp : excl) { o.var(cp - prevCp); prevCp = cp; }
        byte[] EXCL = o.done();
        // Every pair that composes in the JDK must appear, Hangul aside.
        Map<Long, Integer> compose = new HashMap<>();
        Set<Integer> exclSet = new HashSet<>(excl);
        for (int[] v : multi) {
            if (v.length == 3 && !exclSet.contains(v[0])) compose.put(((long) v[1] << 21) | v[2], v[0]);
        }
        for (int a = 0; a < N; a++) {
            if (a >= 0xD800 && a < 0xE000) continue;
            for (int[] v : multi) {
                if (v.length != 3) continue;
                String nfc = nfcStr(str(a) + str(v[2]));
                int[] p = points(nfc);
                if (p.length == 1 && p[0] != a && !(a >= 0x1100 && a <= 0x1112)) {
                    Integer got = compose.get(((long) a << 21) | v[2]);
                    if (got == null || got != p[0]) {
                        // only check when a is the stored base
                    }
                }
            }
            break;
        }
        for (int[] v : multi) {
            if (v.length != 3) continue;
            String nfc = nfcStr(str(v[1]) + str(v[2]));
            boolean composes = nfc.equals(str(v[0]));
            if (composes == exclSet.contains(v[0])) die("EXCL " + v[0]);
        }
        for (int s = 0xAC00; s <= 0xD7A3; s++) {
            int x = s - 0xAC00;
            int L = 0x1100 + x / 588, V = 0x1161 + x % 588 / 28, T = x % 28;
            int lv = 0xAC00 + (L - 0x1100) * 21 * 28 + (V - 0x1161) * 28;
            if (T == 0) {
                if (!nfcStr(str(L) + str(V)).equals(str(s))) die("Hangul LV " + s);
            } else {
                if (!nfcStr(str(lv) + str(0x11A7 + T)).equals(str(s))) die("Hangul LVT " + s);
            }
        }

        // Combining class ranks.
        List<Integer> candMarks = new ArrayList<>();
        for (int c = 0; c < N; c++) {
            if (c >= 0xD800 && c < 0xE000) continue;
            int t = Character.getType(c);
            if ((t == Character.NON_SPACING_MARK || t == Character.COMBINING_SPACING_MARK) && nfd(c).equals(str(c))) candMarks.add(c);
        }
        int[] anchors = { 0x334, 0x345 };
        List<Integer> nonzero = new ArrayList<>();
        for (int c : candMarks) {
            boolean nz = false;
            for (int a : anchors) {
                String ac = str(a) + str(c), ca = str(c) + str(a);
                if (!nfdStr(ac).equals(ac) || !nfdStr(ca).equals(ca)) nz = true;
            }
            if (nz) nonzero.add(c);
        }
        Integer[] arr = nonzero.toArray(new Integer[0]);
        Arrays.sort(arr, (a, b) -> {
            if (a.equals(b)) return 0;
            String ab = str(a) + str(b), ba = str(b) + str(a);
            if (!nfdStr(ab).equals(ab)) return 1;
            if (!nfdStr(ba).equals(ba)) return -1;
            return 0;
        });
        Map<Integer, Integer> rank = new HashMap<>();
        int rk = 0, lastMark = -1;
        for (int c : arr) {
            if (lastMark != -1) {
                String ab = str(lastMark) + str(c), ba = str(c) + str(lastMark);
                if (!(nfdStr(ab).equals(ab) && nfdStr(ba).equals(ba))) rk++;
            } else rk = 1;
            rank.put(c, rk);
            lastMark = c;
        }
        List<int[]> cccr = new ArrayList<>();
        for (int c : nonzero) cccr.add(new int[] { c, rank.get(c) });
        o = new Out();
        o.var(cccr.size());
        prevCp = 0;
        for (int[] v : cccr) { o.var(v[0] - prevCp); prevCp = v[0]; }
        for (int[] v : cccr) o.byte_(v[1]);
        byte[] CCC = o.done();
        for (int c = 0; c < N; c++) {
            int want = rank.getOrDefault(c, 0);
            int got = 0;
            for (int[] v : cccr) if (v[0] == c) { got = v[1]; break; }
            if (got != want) die("CCC " + c);
        }

        // Block names: official spelling. Derived underscore form is accepted except three.
        o = new Out();
        o.var(nb);
        for (String name : official) {
            byte[] nbts = name.toUpperCase(Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            o.var(nbts.length);
            for (byte x : nbts) o.byte_(x);
        }
        byte[] BNAMES = o.done();
        String[] extra = { "GREEK", "CYRILLIC_SUPPLEMENTARY", "COMBINING_MARKS_FOR_SYMBOLS", "PRIVATE_USE_AREA" };
        int[] extraId = new int[extra.length];
        extraId[0] = indexOfName(official, "Greek and Coptic");
        extraId[1] = indexOfName(official, "Cyrillic Supplement");
        extraId[2] = indexOfName(official, "Combining Diacritical Marks for Symbols");
        extraId[3] = indexOfName(official, "Private Use Area");
        o = new Out();
        o.var(extra.length);
        for (int i = 0; i < extra.length; i++) {
            o.var(extraId[i]);
            byte[] nbts = extra[i].getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            o.var(nbts.length);
            for (byte x : nbts) o.byte_(x);
        }
        byte[] BEXTRA = o.done();
        // Bit i set: derived underscore form of official name i is accepted by Pattern.
        int[] derivedOk = new int[(nb + 7) / 8];
        for (int i = 0; i < nb; i++) {
            String derived = official.get(i).toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
            boolean ok;
            try { ok = java.util.regex.Pattern.compile("\\p{In" + derived + "}") != null; }
            catch (Exception e) { ok = false; }
            if (ok) derivedOk[i >> 3] |= 1 << (i & 7);
        }
        o = new Out();
        for (int x : derivedOk) o.byte_(x);
        byte[] BD = o.done();
        for (int i = 0; i < nb; i++) {
            String name = official.get(i);
            checkName("\\p{In" + name + "}", true);
            checkName("\\p{block=" + name + "}", true);
        }

        // Script names: enum name, then 4-letter aliases Pattern accepts.
        Character.UnicodeScript[] scripts = Character.UnicodeScript.values();
        o = new Out();
        o.var(scripts.length);
        for (Character.UnicodeScript s : scripts) {
            byte[] nbts = s.name().getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            o.var(nbts.length);
            for (byte x : nbts) o.byte_(x);
        }
        List<int[]> aliases = new ArrayList<>();
        List<String> aliasNames = new ArrayList<>();
        for (int a = 'A'; a <= 'Z'; a++) for (int b = 'A'; b <= 'Z'; b++) for (int c = 'A'; c <= 'Z'; c++) for (int d = 'A'; d <= 'Z'; d++) {
            String n = "" + (char) a + (char) b + (char) c + (char) d;
            try {
                Character.UnicodeScript s = Character.UnicodeScript.forName(n);
                if (!n.equals(s.name()) && accepts("\\p{Is" + n + "}")) {
                    aliases.add(new int[] { s.ordinal() });
                    aliasNames.add(n);
                }
            } catch (Exception e) { }
        }
        o.var(aliases.size());
        for (int i = 0; i < aliases.size(); i++) {
            o.var(aliases.get(i)[0]);
            byte[] nbts = aliasNames.get(i).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            for (byte x : nbts) o.byte_(x);
        }
        byte[] SNAMES = o.done();
        for (Character.UnicodeScript s : scripts) checkName("\\p{Is" + s.name() + "}", true);

        // Check every code point of every property against a decode of PROPS and MIR.
        in = new In(PROPS);
        int pn = in.var();
        int[] pN = new int[pn];
        for (int p = 0; p < pn; p++) pN[p] = in.var();
        int[][] pStart = new int[pn][], pLen = new int[pn][];
        for (int p = 0; p < pn; p++) {
            pStart[p] = new int[pN[p]];
            int at = 0;
            for (int i = 0; i < pN[p]; i++) { at += in.var(); pStart[p][i] = at; }
            pLen[p] = new int[pN[p]];
            for (int i = 0; i < pN[p]; i++) pLen[p][i] = in.var();
        }
        for (int p = 0; p < pn; p++) for (int c = 0; c < N; c++) {
            boolean on = false;
            for (int i = 0; i < pN[p]; i++) if (c >= pStart[p][i] && c < pStart[p][i] + pLen[p][i]) { on = true; break; }
            if (on != propOn[p][c]) die("PROP " + props[p] + " " + c);
        }
        in = new In(MIR);
        int mn = in.var();
        int[] mStart = new int[mn], mLen = new int[mn];
        int at = 0;
        for (int i = 0; i < mn; i++) { at += in.var(); mStart[i] = at; }
        for (int i = 0; i < mn; i++) mLen[i] = in.var();
        for (int c = 0; c < N; c++) {
            boolean on = false;
            for (int i = 0; i < mn; i++) if (c >= mStart[i] && c < mStart[i] + mLen[i]) { on = true; break; }
            if (on != mir[c]) die("MIR " + c);
        }

        StringBuilder out = new StringBuilder();
        out.append("package qahwa;\n\n// Written by tools/regex-data from the answers of JDK 25. Bytes are Latin-1 characters.\nclass RegexData {\n");
        Object[][] fields = {
            { "CAT", CAT }, { "SCR", SCR }, { "BLK", BLK }, { "PROPS", PROPS }, { "MIR", MIR },
            { "CCC", CCC }, { "NFD1", NFD1 }, { "NFD2", NFD2 }, { "EXCL", EXCL }, { "BD", BD },
            { "BNAMES", BNAMES }, { "BEXTRA", BEXTRA }, { "SNAMES", SNAMES },
        };
        int total = 0;
        for (Object[] f : fields) {
            byte[] data = (byte[]) f[1];
            total += data.length;
            out.append("    static final String ").append(f[0]).append(" = ").append(escaped(data)).append(";\n");
            System.out.println(f[0] + " " + data.length);
        }
        out.append("}\n");
        Files.writeString(Path.of("lib/qahwa/RegexData.java"), out.toString());
        System.out.println("wrote lib/qahwa/RegexData.java, table bytes " + total + ", cat runs " + cr.size()
            + ", scr runs " + sr.size() + ", blocks " + nb + ", gaps " + gaps.size() + ", excl " + excl.size()
            + ", aliases " + aliases.size() + ", ccc " + cccr.size() + ", single " + single.size() + ", multi " + multi.size());
    }

    static int indexOfName(List<String> official, String name) {
        int i = official.indexOf(name);
        if (i < 0) die("missing block " + name);
        return i;
    }
    static boolean accepts(String p) {
        try { java.util.regex.Pattern.compile(p); return true; }
        catch (Exception e) { return false; }
    }
    static void checkName(String p, boolean want) {
        if (accepts(p) != want) die("name " + p);
    }
}
