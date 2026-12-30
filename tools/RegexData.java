import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;

/**
 * Writes lib/qahwa/RegexData.java from the answers of JDK 25. The byte strings hold compact tables:
 * categories, scripts and blocks as runs; binary properties and mirrored as ranges; canonical
 * decompositions, combining classes and compositions; and the names of scripts and blocks.
 * Run with tools/regex-data. `tools/blocks.txt` gives the Unicode 16 block names.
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
    }
    static int[] cat, scr, blk;

    static List<int[]> runs(int[] a) {
        List<int[]> r = new ArrayList<>();
        int i = 0;
        while (i < N) {
            int j = i + 1;
            while (j < N && a[j] == a[i]) j++;
            r.add(new int[] { i, j - i, a[i] });
            i = j;
        }
        return r;
    }
    static void ranges(Out o, boolean[] on) {
        List<int[]> r = new ArrayList<>();
        int i = 0;
        while (i < N) {
            if (!on[i]) { i++; continue; }
            int j = i + 1;
            while (j < N && on[j]) j++;
            r.add(new int[] { i, j - i });
            i = j;
        }
        o.var(r.size());
        int end = 0;
        for (int[] x : r) { o.var(x[0] - end); o.var(x[1]); end = x[0] + x[1]; }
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
    static String nfd(int cp) {
        return Normalizer.normalize(new String(Character.toChars(cp)), Normalizer.Form.NFD);
    }
    static String nfdStr(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD);
    }
    static String str(int cp) { return new String(Character.toChars(cp)); }
    static String nfcStr(String s) { return Normalizer.normalize(s, Normalizer.Form.NFC); }
    static int[] points(String s) {
        int[] a = new int[s.codePointCount(0, s.length())];
        for (int i = 0, k = 0; i < s.length(); k++) { int cp = s.codePointAt(i); a[k] = cp; i += Character.charCount(cp); }
        return a;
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
    static List<int[]> parseBlocks() throws IOException {
        List<int[]> list = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("tools/blocks.txt"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            int semi = line.indexOf(';');
            String range = line.substring(0, semi).trim();
            int dots = range.indexOf("..");
            int lo = Integer.parseInt(range.substring(0, dots), 16);
            int hi = Integer.parseInt(range.substring(dots + 2), 16);
            list.add(new int[] { lo, hi, line.substring(semi + 1).trim().hashCode() });
        }
        return list;
    }
    public static void main(String[] args) throws Exception {
        // Categories and scripts.
        cat = new int[N];
        scr = new int[N];
        for (int c = 0; c < N; c++) {
            cat[c] = Character.getType(c);
            scr[c] = Character.UnicodeScript.of(c).ordinal();
        }
        Out o = new Out();
        List<int[]> cr = runs(cat);
        o.var(cr.size());
        int end = 0;
        for (int[] r : cr) { o.var(r[0] - end); o.byte_(r[2]); end = r[0] + r[1]; }
        String CAT = escaped(o.done());

        o = new Out();
        List<int[]> sr = runs(scr);
        o.var(sr.size());
        end = 0;
        for (int[] r : sr) { o.var(r[0] - end); o.var(r[2]); end = r[0] + r[1]; }
        String SCR = escaped(o.done());

        // Blocks in the order UnicodeBlock.of first shows them, then any rest.
        LinkedHashMap<Character.UnicodeBlock, Integer> bmap = new LinkedHashMap<>();
        blk = new int[N];
        for (int c = 0; c < N; c++) {
            Character.UnicodeBlock b = Character.UnicodeBlock.of(c);
            if (b == null) { blk[c] = -1; continue; }
            Integer id = bmap.get(b);
            if (id == null) { id = bmap.size(); bmap.put(b, id); }
            blk[c] = id;
        }
        // Names by range from blocks.txt.
        List<int[]> rb = parseBlocks();
        Map<String, String> officialByRange = new LinkedHashMap<>();
        // Read names again from the file, matching by start/end.
        List<String> ranges = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("tools/blocks.txt"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            int semi = line.indexOf(';');
            ranges.add(line.substring(0, semi).trim());
            names.add(line.substring(semi + 1).trim());
        }
        // For every block object, find its range and public field names.
        Map<Character.UnicodeBlock, int[]> bounds = new LinkedHashMap<>();
        for (int c = 0; c < N; c++) if (blk[c] >= 0) {
            Character.UnicodeBlock b = Character.UnicodeBlock.of(c);
            // expensive if called every c; only update via field objects later
        }
        ArrayList<Character.UnicodeBlock> blocks = new ArrayList<>(bmap.keySet());
        Map<Character.UnicodeBlock, List<String>> fields = new IdentityHashMap<>();
        for (Field f : Character.UnicodeBlock.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == Character.UnicodeBlock.class) {
                Character.UnicodeBlock b = (Character.UnicodeBlock) f.get(null);
                if (b == null) continue;
                fields.computeIfAbsent(b, k -> new ArrayList<>()).add(f.getName());
                if (!bmap.containsKey(b)) { bmap.put(b, blocks.size()); blocks.add(b); }
            }
        }
        // Find min/max from blk once per block.
        int[] min = new int[blocks.size()], max = new int[blocks.size()];
        Arrays.fill(min, Integer.MAX_VALUE); Arrays.fill(max, -1);
        for (int c = 0; c < N; c++) if (blk[c] >= 0) {
            int id = blk[c];
            if (c < min[id]) min[id] = c;
            if (c > max[id]) max[id] = c;
        }
        Map<String, Integer> blockId = new IdentityHashMap<>();
        StringBuilder BN = new StringBuilder();
        List<String> blockLines = new ArrayList<>();
        Out bn = new Out();
        bn.var(blocks.size());
        // Extra aliases: [id, name]
        List<String> extra = new ArrayList<>();
        for (int id = 0; id < blocks.size(); id++) {
            Character.UnicodeBlock b = blocks.get(id);
            String official = null;
            for (int i = 0; i < ranges.size(); i++) {
                String r = ranges.get(i);
                int dots = r.indexOf("..");
                if (min[id] <= max[id] && Integer.parseInt(r.substring(0, dots), 16) == min[id] && Integer.parseInt(r.substring(dots + 2), 16) == max[id]) {
                    official = names.get(i);
                    break;
                }
            }
            List<String> fl = fields.getOrDefault(b, List.of(b.toString()));
            if (official == null) official = String.join(" ", fl.get(0).split("_"));
            String up = official.toUpperCase(Locale.ROOT);
            byte[] nb = up.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            bn.var(nb.length); for (byte x : nb) bn.byte_(x);
            // Make the aliases the JDK accepts.
            String derived = up.replaceAll("[^A-Z0-9]", "_");
            Set<String> al = new LinkedHashSet<>();
            for (String f : fl) al.add(f);
            al.add(derived);
            for (String a : al) {
                try {
                    if (Character.UnicodeBlock.forName(a) == b) {
                        String norm = a.toUpperCase(Locale.ROOT).replace(" ", "");
                        // derived is accepted iff flag says so; we store all aliases except official normalized
                        if (!norm.equals(up.replace(" ", "")) && !norm.equals(derived)) extra.add(id + "\t" + norm);
                    }
                } catch (Exception e) { }
            }
            // If derived was accepted, note it in a bit table later. Check separately.
            String dnorm = derived;
            boolean ok;
            try { ok = Character.UnicodeBlock.forName(dnorm) == b; } catch (Exception e) { ok = false; }
            blockLines.add(id + "\t" + official + "\t" + (ok ? "1" : "0") + "\t" + String.join(",", fl));
        }
        String BNAMES = escaped(bn.done());
        // Bitset saying whether the derived field alias is accepted.
        int[] derivedOk = new int[(blocks.size() + 7) / 8];
        for (String l : blockLines) {
            String[] p = l.split("\t");
            if (p[2].equals("1")) { int id = Integer.parseInt(p[0]); derivedOk[id >> 3] |= 1 << (id & 7); }
        }
        Out be = new Out();
        be.var(extra.size());
        for (String a : extra) {
            String[] p = a.split("\t", 2);
            be.var(Integer.parseInt(p[0]));
            byte[] nb = p[1].getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            be.var(nb.length); for (byte x : nb) be.byte_(x);
        }
        String BEXTRA = escaped(be.done());
        StringBuilder bits = new StringBuilder();
        for (int x : derivedOk) bits.append(String.format("%08x", x));
        Out bdo = new Out();
        for (int x : derivedOk) bdo.byte_(x);
        String BD = escaped(bdo.done());

        // Block runs, only non-null ranges.
        o = new Out();
        List<int[]> brr = new ArrayList<>();
        int bi = 0;
        while (bi < N) {
            if (blk[bi] < 0) { bi++; continue; }
            int bj = bi + 1;
            while (bj < N && blk[bj] == blk[bi]) bj++;
            brr.add(new int[] { bi, bj - bi, blk[bi] });
            bi = bj;
        }
        o.var(brr.size());
        end = 0;
        for (int[] r : brr) { o.var(r[0] - end); o.var(r[1]); o.var(r[2]); end = r[0] + r[1]; }
        String BLK = escaped(o.done());

        // Binary properties as ranges.
        String[] props = { "Ideographic", "White_Space", "Hex_Digit", "Join_Control", "Noncharacter_Code_Point", "Emoji", "Emoji_Presentation", "Emoji_Modifier", "Emoji_Modifier_Base", "Emoji_Component", "Extended_Pictographic" };
        o = new Out();
        o.var(props.length);
        for (String p : props) ranges(o, prop(p));
        String PROPS = escaped(o.done());

        // Mirrored ranges.
        boolean[] mir = new boolean[N];
        for (int c = 0; c < N; c++) mir[c] = Character.isMirrored(c);
        o = new Out(); ranges(o, mir);
        String MIR = escaped(o.done());

        // Canonical decompositions.
        List<int[]> single = new ArrayList<>(), multi = new ArrayList<>();
        int[] nfdLen = new int[N];
        for (int c = 0; c < N; c++) {
            if (c >= 0xD800 && c < 0xE000) continue;
            String s = str(c), d = nfd(c);
            if (d.equals(s)) continue;
            int[] a = points(d);
            nfdLen[c] = a.length;
            if (c >= 0xAC00 && c <= 0xD7A3) continue; // Hangul is a formula.
            if (a.length == 1) single.add(new int[] { c, a[0] });
            else { int[] v = new int[a.length + 1]; v[0] = c; System.arraycopy(a, 0, v, 1, a.length); multi.add(v); }
        }
        o = new Out();
        o.var(single.size());
        int prevCp = 0, prevT = 0;
        for (int[] v : single) { o.var(v[0] - prevCp); o.zz(v[1] - prevT); prevCp = v[0]; prevT = v[1]; }
        String NFD1 = escaped(o.done());

        // Multi decompositions, columnar with a small base and mark dictionary.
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
        prevT = 0;
        for (int b : bases) { o.var(Math.abs(b - prevT)); /* not ideal */ }
        // Rewrite base table cleanly below; rebuild whole blob properly.
        o = new Out();
        o.var(multi.size());
        prevCp = 0;
        for (int[] v : multi) { o.var(v[0] - prevCp); prevCp = v[0]; }
        for (int[] v : multi) o.byte_(v.length - 2);
        o.var(bases.size());
        for (int i = 0; i < bases.size(); i++) o.var(i == 0 ? bases.get(i) : bases.get(i) - bases.get(i - 1));
        prevT = 0; // previous base index
        for (int[] v : multi) { int x = bidx.get(v[1]); o.zz(x - prevT); prevT = x; }
        o.var(marks.size());
        for (int i = 0; i < marks.size(); i++) o.var(i == 0 ? marks.get(i) : marks.get(i) - marks.get(i - 1));
        for (int[] v : multi) for (int i = 2; i < v.length; i++) o.var(midx.get(v[i]));
        String NFD2 = escaped(o.done());

        // Which length-2 entries compose back in NFC.
        byte[] comp = new byte[(multi.size() + 7) / 8];
        int ci = 0;
        for (int[] v : multi) {
            if (v.length == 3 && nfcStr(str(v[1]) + str(v[2])).equals(str(v[0]))) comp[ci >> 3] |= 1 << (ci & 7);
            ci++;
        }
        String COMP = escaped(comp);

        // Combining class ranks, by sorting marks with the JDK's Normalizer.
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
        int rk = 0, last = -1;
        for (int c : arr) {
            if (last != -1) {
                String ab = str(last) + str(c), ba = str(c) + str(last);
                if (nfdStr(ab).equals(ab) && nfdStr(ba).equals(ba)) { /* same class */ }
                else rk++;
            } else rk = 1;
            rank.put(c, rk);
            last = c;
        }
        int[] ccc = new int[N];
        for (int c : nonzero) ccc[c] = rank.get(c);
        List<int[]> cccr = new ArrayList<>();
        for (int c = 0; c < N; c++) if (ccc[c] > 0) cccr.add(new int[] { c, ccc[c] });
        o = new Out();
        o.var(cccr.size());
        prevCp = 0;
        for (int[] v : cccr) { o.var(v[0] - prevCp); o.byte_(v[1]); prevCp = v[0]; }
        String CCC = escaped(o.done());

        // Script names: enum names and all 4-letter aliases the JDK accepts.
        List<int[]> scriptNames = new ArrayList<>();
        for (Character.UnicodeScript s : Character.UnicodeScript.values()) {
            String n = s.name();
            scriptNames.add(new int[] { s.ordinal(), 0 });
            StringBuilder sb = new StringBuilder();
            sb.append(s.name());
            // encode names separately below
        }
        List<String> snList = new ArrayList<>();
        for (Character.UnicodeScript s : Character.UnicodeScript.values()) snList.add(s.ordinal() + "\t" + s.name());
        for (int a = 'a'; a <= 'z'; a++) for (int b = 'a'; b <= 'z'; b++) for (int c = 'a'; c <= 'z'; c++) for (int d = 'a'; d <= 'z'; d++) {
            char[] ch = { (char) a, (char) b, (char) c, (char) d };
            String n = new String(ch);
            try {
                Character.UnicodeScript s = Character.UnicodeScript.forName(n);
                String up = n.toUpperCase(Locale.ROOT);
                if (!up.equals(s.name())) snList.add(s.ordinal() + "\t" + up);
            } catch (Exception e) { }
        }
        // Deduplicate names per script.
        LinkedHashMap<String, Integer> seenNames = new LinkedHashMap<>();
        for (String e : new TreeSet<>(snList)) {
            String[] p = e.split("\t");
            seenNames.put(p[1], Integer.parseInt(p[0]));
        }
        o = new Out();
        o.var(seenNames.size());
        for (Map.Entry<String, Integer> e : seenNames.entrySet()) {
            o.var(e.getValue());
            byte[] nb = e.getKey().getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            o.var(nb.length); for (byte x : nb) o.byte_(x);
        }
        String SNAMES = escaped(o.done());

        // Write the file.
        StringBuilder out = new StringBuilder();
        out.append("package qahwa;\n\n// Written by tools/regex-data from the answers of JDK 25. Bytes are Latin-1 characters.\nclass RegexData {\n");
        String[][] dataFields = {
            { "CAT", CAT }, { "SCR", SCR }, { "BLK", BLK }, { "PROPS", PROPS }, { "MIR", MIR },
            { "CCC", CCC }, { "NFD1", NFD1 }, { "NFD2", NFD2 }, { "COMP", COMP }, { "BD", BD },
            { "BNAMES", BNAMES }, { "BEXTRA", BEXTRA }, { "SNAMES", SNAMES },
        };
        for (String[] f : dataFields) out.append("    static final String ").append(f[0]).append(" = ").append(f[1]).append(";\n");
        out.append("}\n");
        Files.writeString(Path.of("lib/qahwa/RegexData.java"), out.toString());
        System.out.println("wrote lib/qahwa/RegexData.java, bytes " + out.length() + ", blocks " + blocks.size() + ", extra " + extra.size() + ", ccc " + cccr.size() + ", single " + single.size() + ", multi " + multi.size() + ", marks " + marks.size());
    }
}
