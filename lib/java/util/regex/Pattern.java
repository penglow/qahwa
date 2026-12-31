package java.util.regex;

public final class Pattern implements java.io.Serializable {
    public static final int UNIX_LINES = 0x01;
    public static final int CASE_INSENSITIVE = 0x02;
    public static final int COMMENTS = 0x04;
    public static final int MULTILINE = 0x08;
    public static final int LITERAL = 0x10;
    public static final int DOTALL = 0x20;
    public static final int UNICODE_CASE = 0x40;
    public static final int CANON_EQ = 0x80;
    public static final int UNICODE_CHARACTER_CLASS = 0x100;

    static final int DONE = 0, LIT = 1, ANY = 2, KIND = 3, CLASS = 4, BRANCH = 5,
        GROUP_START = 6, GROUP_END = 7, QUANT = 8, BACKREF = 9, ANCHOR = 10, LOOK = 11,
        ATOMIC = 12, SEQ = 13, LINEBREAK = 14, PROP = 15, GRAPHEME = 16, GB = 17;
    static final int ALL_FLAGS = UNIX_LINES | CASE_INSENSITIVE | COMMENTS | MULTILINE | LITERAL | DOTALL | UNICODE_CASE | CANON_EQ | UNICODE_CHARACTER_CLASS;

    static final class Node {
        final int kind;
        int a, b, min, max, mode, flags;
        Node next, child, alt;
        int[] ranges;
        Node[] classNodes;
        boolean negated;

        Node(int kind) {
            this.kind = kind;
        }
    }

    final String regex;
    final int flags;
    final Node root;
    final int groupCount;
    final String[] nameKeys;
    final int[] nameVals;
    private Map<String, Integer> namedMap;

    private Pattern(String regex, int flags) {
        if (regex == null) Fail.nothing("regex");
        if ((flags & ~ALL_FLAGS) != 0) Fail.argument("Unknown flag 0x" + Integer.toHexString(flags));
        if ((flags & UNICODE_CHARACTER_CLASS) != 0) flags |= UNICODE_CASE;
        this.regex = regex;
        this.flags = flags;
        Compiler c = new Compiler(regex, flags);
        this.root = c.compile();
        this.groupCount = c.groups;
        if (c.nameN == 0) {
            this.nameKeys = null;
            this.nameVals = null;
        } else {
            this.nameKeys = new String[c.nameN];
            this.nameVals = new int[c.nameN];
            System.arraycopy(c.nameKeys, 0, this.nameKeys, 0, c.nameN);
            System.arraycopy(c.nameVals, 0, this.nameVals, 0, c.nameN);
        }
    }

    int groupIndexOf(String name) {
        if (nameKeys != null) {
            for (int i = 0; i < nameKeys.length; i++) if (nameKeys[i].equals(name)) return nameVals[i];
        }
        return -1;
    }

    public static Pattern compile(String regex) {
        return new Pattern(regex, 0);
    }

    public static Pattern compile(String regex, int flags) {
        return new Pattern(regex, flags);
    }

    public static boolean matches(String regex, CharSequence input) {
        return compile(regex).matcher(input).matches();
    }

    public static String quote(String s) {
        int i = s.indexOf("\\E");
        if (i < 0) return "\\Q" + s + "\\E";
        StringBuilder sb = new StringBuilder(s.length() * 2);
        sb.append("\\Q");
        int cur = 0;
        while (i >= 0) {
            sb.append(s, cur, i).append("\\E\\\\E\\Q");
            cur = i + 2;
            i = s.indexOf("\\E", cur);
        }
        return sb.append(s, cur, s.length()).append("\\E").toString();
    }

    public Matcher matcher(CharSequence input) {
        return new Matcher(this, input);
    }

    public String pattern() {
        return regex;
    }

    public String toString() {
        return regex;
    }

    public int flags() {
        return flags;
    }

    public Map<String, Integer> namedGroups() {
        if (namedMap == null) {
            if (nameKeys == null) {
                namedMap = Collections.emptyMap();
            } else {
                HashMap<String, Integer> m = new HashMap<>();
                for (int i = 0; i < nameKeys.length; i++) m.put(nameKeys[i], Integer.valueOf(nameVals[i]));
                namedMap = Collections.unmodifiableMap(m);
            }
        }
        return namedMap;
    }

    private String[] splitImpl(CharSequence input, int limit, boolean withDelims) {
        int index = 0, parts = 0;
        boolean matchLimited = limit > 0;
        ArrayList<String> list = new ArrayList<>();
        Matcher m = matcher(input);
        while (m.find()) {
            if (!matchLimited || parts < limit - 1) {
                if (index == 0 && index == m.start() && m.start() == m.end()) continue;
                list.add(input.subSequence(index, m.start()).toString());
                if (withDelims) list.add(input.subSequence(m.start(), m.end()).toString());
                parts++;
                index = m.end();
            } else if (parts == limit - 1) {
                list.add(input.subSequence(index, input.length()).toString());
                parts++;
                index = m.end();
                break;
            }
        }
        if (index == 0) return new String[] { input.toString() };
        if (!matchLimited || parts < limit) list.add(input.subSequence(index, input.length()).toString());
        int resultSize = list.size();
        if (limit == 0) while (resultSize > 0 && list.get(resultSize - 1).length() == 0) resultSize--;
        String[] res = new String[resultSize];
        for (int i = 0; i < resultSize; i++) res[i] = list.get(i);
        return res;
    }

    public String[] splitWithDelimiters(CharSequence input, int limit) {
        return splitImpl(input, limit, true);
    }

    public String[] split(CharSequence input) {
        return split(input, 0);
    }

    public String[] split(CharSequence input, int limit) {
        return splitImpl(input, limit, false);
    }

    public Stream<String> splitAsStream(CharSequence input) {
        return Arrays.stream(split(input, 0));
    }

    public Predicate<String> asPredicate() {
        return s -> matcher(s).find();
    }

    public Predicate<String> asMatchPredicate() {
        return s -> matcher(s).matches();
    }

    static int cpAt(CharSequence s, int i, int end) {
        char a = s.charAt(i);
        if (Character.isHighSurrogate(a) && i + 1 < end) {
            char b = s.charAt(i + 1);
            if (Character.isLowSurrogate(b)) return Character.toCodePoint(a, b);
        }
        return a;
    }

    static boolean isLineTerm(int c, int flags) {
        if ((flags & UNIX_LINES) != 0) return c == '\n';
        return c == '\n' || c == '\r' || c == 0x85 || c == 0x2028 || c == 0x2029;
    }

    static boolean isKind(int kind, int c, int flags) {
        boolean uni = (flags & UNICODE_CHARACTER_CLASS) != 0;
        boolean is;
        switch (kind) {
            case 'd': case 'D': is = uni ? Character.isDigit(c) : (c >= '0' && c <= '9'); break;
            case 's': case 'S': is = uni ? Character.isWhitespace(c) : (c == ' ' || c == '\t' || c == '\n' || c == '\f' || c == '\r' || c == 0x0B); break;
            case 'w': case 'W': is = uni ? (c == '_' || Character.isLetterOrDigit(c)) : (c < 128 && (c == '_' || Character.isLetterOrDigit(c))); break;
            case 'h': case 'H': is = c == ' ' || c == '\t' || c == 0xA0 || c == 0x1680 || c == 0x180E || (c >= 0x2000 && c <= 0x200A) || c == 0x202F || c == 0x205F || c == 0x3000; break;
            case 'v': case 'V': is = (c >= 0x0A && c <= 0x0D) || c == 0x85 || c == 0x2028 || c == 0x2029; break;
            default: is = false;
        }
        return is == (kind >= 'a');
    }

    static boolean sameChar(int a, int b, int flags) {
        if (a == b) return true;
        if ((flags & CASE_INSENSITIVE) == 0) return false;
        if ((flags & UNICODE_CASE) != 0) {
            return Character.toUpperCase(a) == Character.toUpperCase(b) || Character.toLowerCase(a) == Character.toLowerCase(b);
        }
        if (a < 128 && b < 128) {
            int la = a >= 'A' && a <= 'Z' ? a + 32 : a;
            int lb = b >= 'A' && b <= 'Z' ? b + 32 : b;
            return la == lb;
        }
        return false;
    }

    static boolean inClass(Node n, int c, int flags) {
        boolean match = false;
        if (n.ranges != null) {
            for (int i = 0; i < n.ranges.length; i += 2) {
                int lo = n.ranges[i], hi = n.ranges[i + 1];
                if (lo == -1) {
                    if (isKind(hi, c, flags)) {
                        match = true;
                        break;
                    }
                } else {
                    if (c >= lo && c <= hi) {
                        match = true;
                        break;
                    }
                    if ((flags & CASE_INSENSITIVE) != 0) {
                        int alt = (flags & UNICODE_CASE) != 0
                            ? (Character.isUpperCase(c) ? Character.toLowerCase(c) : Character.toUpperCase(c))
                            : (c >= 'A' && c <= 'Z' ? c + 32 : c >= 'a' && c <= 'z' ? c - 32 : c);
                        if (alt >= lo && alt <= hi) {
                            match = true;
                            break;
                        }
                    }
                }
            }
        }
        if (!match && n.classNodes != null) {
            for (Node sub : n.classNodes) {
                if (sub.kind == PROP ? inProp(sub, c) : inClass(sub, c, flags)) {
                    match = true;
                    break;
                }
            }
        }
        if (n.negated) match = !match;
        if (match && n.alt != null) {
            return inClass(n.alt, c, flags);
        }
        return match;
    }

    static int searchMinLen(Node n) {
        int sum = 0;
        for (; n != null && n.kind != DONE; n = n.next) {
            switch (n.kind) {
                case LIT:
                    if ((n.flags & CANON_EQ) != 0) return 0;
                    sum += n.a > 0xFFFF ? 2 : 1;
                    break;
                case ANY: case KIND: case CLASS: case LINEBREAK: case PROP: case GRAPHEME: sum++; break;
                case BACKREF: return 0;
                case BRANCH:
                    if (n.next == null || n.next.kind == DONE) {
                        sum += Math.min(searchMinLen(n.child), searchMinLen(n.alt));
                    }
                    break;
                case QUANT: sum += n.min * searchMinLen(n.child); break;
                case ATOMIC: sum += searchMinLen(n.child); break;
                default: break;
            }
        }
        return sum;
    }

    static int minLen(Node n) {
        int sum = 0;
        for (; n != null && n.kind != DONE; n = n.next) {
            switch (n.kind) {
                case LIT: case ANY: case KIND: case CLASS: case BACKREF: case LINEBREAK: case PROP: case GRAPHEME:
                    if (n.kind == BACKREF) return 0;
                    sum += n.kind == LIT && n.a > 0xFFFF ? 2 : n.kind == GRAPHEME ? 1 : 1;
                    break;
                case BRANCH:
                    int m1 = minLen(n.child), m2 = minLen(n.alt);
                    sum += Math.min(m1, m2);
                    break;
                case QUANT:
                    sum += n.min * minLen(n.child);
                    break;
                case ATOMIC:
                    sum += minLen(n.child);
                    break;
                default:
                    break;
            }
        }
        return sum;
    }

    static boolean classWide(Node n) {
        if (n.ranges != null) {
            for (int i = 0; i < n.ranges.length; i += 2) {
                if (n.ranges[i] != -1 && (n.ranges[i] > 0xFFFF || n.ranges[i + 1] > 0xFFFF)) return true;
            }
        }
        if (n.classNodes != null) {
            for (Node sub : n.classNodes) {
                if (sub.kind == CLASS && classWide(sub)) return true;
            }
        }
        return n.alt != null && classWide(n.alt);
    }

    static int maxLen(Node n) {
        int sum = 0;
        for (; n != null && n.kind != DONE; n = n.next) {
            int cur;
            switch (n.kind) {
                case LIT: cur = n.a > 0xFFFF ? 2 : 1; break;
                case ANY: case KIND: case PROP: cur = 1; break;
                case CLASS: cur = classWide(n) ? 2 : 1; break;
                case LINEBREAK: case GRAPHEME: cur = 16; break;
                case BACKREF: return -1;
                case BRANCH:
                    int m1 = maxLen(n.child), m2 = maxLen(n.alt);
                    if (m1 < 0 || m2 < 0) return -1;
                    cur = Math.max(m1, m2);
                    break;
                case QUANT:
                    if (n.max < 0) return -1;
                    int cm = maxLen(n.child);
                    if (cm < 0) return -1;
                    cur = n.max * cm;
                    break;
                case ATOMIC:
                    cur = maxLen(n.child);
                    if (cur < 0) return -1;
                    break;
                default:
                    cur = 0;
                    break;
            }
            if (cur > 1000000 || sum > 1000000 - cur) return -1;
            sum += cur;
        }
        return sum;
    }

    static boolean inProp(Node n, int c) {
        boolean yes;
        switch (n.a) {
            case 0: yes = RegexTables.posix(n.b, c, (n.flags & UNICODE_CHARACTER_CLASS) != 0); break;
            case 1: yes = RegexTables.javaProp(n.b, c); break;
            case 2: yes = RegexTables.binary(n.b, c); break;
            case 3:
                yes = inCategory(n.b, c);
                if (!yes && (n.flags & CASE_INSENSITIVE) != 0 && (n.b == 1 || n.b == 2 || n.b == 3)) {
                    yes = inCategory(n.b, Character.toUpperCase(c)) || inCategory(n.b, Character.toLowerCase(c));
                }
                break;
            case 4: yes = RegexTables.script(c) == n.b; break;
            default: yes = RegexTables.block(c) == n.b; break;
        }
        return yes != n.negated;
    }

    static boolean inCategory(int id, int c) {
        int t = RegexTables.category(c);
        if (id == -1) return t >= 1 && t <= 5;
        if (id == -2) return t >= 1 && t <= 3;
        if (id == -3) return t >= 1 && t <= 5 || t >= 9 && t <= 11;
        if (id == -4) return t >= 6 && t <= 8;
        if (id == -5) return t >= 9 && t <= 11;
        if (id == -6) return t >= 20 && t <= 24 || t == 29 || t == 30;
        if (id == -7) return t >= 25 && t <= 28;
        if (id == -8) return t >= 12 && t <= 14;
        if (id == -9) return t == 0 || t == 15 || t == 16 || t == 18 || t == 19;
        return t == id;
    }

    static int posixId(String name) {
        if (name.equals("Lower")) return 0;
        if (name.equals("Upper")) return 1;
        if (name.equals("ASCII")) return 2;
        if (name.equals("Alpha")) return 3;
        if (name.equals("Digit")) return 4;
        if (name.equals("Alnum")) return 5;
        if (name.equals("Punct")) return 6;
        if (name.equals("Graph")) return 7;
        if (name.equals("Print")) return 8;
        if (name.equals("Blank")) return 9;
        if (name.equals("Cntrl")) return 10;
        if (name.equals("XDigit")) return 11;
        if (name.equals("Space")) return 12;
        return -1;
    }

    static int javaId(String name) {
        if (name.equals("javaLowerCase")) return 0;
        if (name.equals("javaUpperCase")) return 1;
        if (name.equals("javaTitleCase")) return 2;
        if (name.equals("javaDigit")) return 3;
        if (name.equals("javaDefined")) return 4;
        if (name.equals("javaLetter")) return 5;
        if (name.equals("javaLetterOrDigit")) return 6;
        if (name.equals("javaJavaIdentifierStart")) return 7;
        if (name.equals("javaJavaIdentifierPart")) return 8;
        if (name.equals("javaUnicodeIdentifierStart")) return 9;
        if (name.equals("javaUnicodeIdentifierPart")) return 10;
        if (name.equals("javaIdentifierIgnorable")) return 11;
        if (name.equals("javaISOControl")) return 12;
        if (name.equals("javaMirrored")) return 13;
        if (name.equals("javaWhitespace")) return 14;
        if (name.equals("javaSpaceChar")) return 15;
        if (name.equals("javaAlphabetic")) return 16;
        if (name.equals("javaIdeographic")) return 17;
        return -1;
    }

    static int categoryId(String name) {
        if (name.equals("L")) return -1;
        if (name.equals("LC")) return -2;
        if (name.equals("LD")) return -3;
        if (name.equals("Lu")) return 1;
        if (name.equals("Ll")) return 2;
        if (name.equals("Lt")) return 3;
        if (name.equals("Lm")) return 4;
        if (name.equals("Lo")) return 5;
        if (name.equals("M")) return -4;
        if (name.equals("Mn")) return 6;
        if (name.equals("Me")) return 7;
        if (name.equals("Mc")) return 8;
        if (name.equals("N")) return -5;
        if (name.equals("Nd")) return 9;
        if (name.equals("Nl")) return 10;
        if (name.equals("No")) return 11;
        if (name.equals("P")) return -6;
        if (name.equals("Pd")) return 20;
        if (name.equals("Ps")) return 21;
        if (name.equals("Pe")) return 22;
        if (name.equals("Pc")) return 23;
        if (name.equals("Po")) return 24;
        if (name.equals("Pi")) return 29;
        if (name.equals("Pf")) return 30;
        if (name.equals("S")) return -7;
        if (name.equals("Sm")) return 25;
        if (name.equals("Sc")) return 26;
        if (name.equals("Sk")) return 27;
        if (name.equals("So")) return 28;
        if (name.equals("Z")) return -8;
        if (name.equals("Zs")) return 12;
        if (name.equals("Zl")) return 13;
        if (name.equals("Zp")) return 14;
        if (name.equals("C")) return -9;
        if (name.equals("Cn")) return 0;
        if (name.equals("Cc")) return 15;
        if (name.equals("Cf")) return 16;
        if (name.equals("Co")) return 18;
        if (name.equals("Cs")) return 19;
        return -10;
    }

    static int binaryId(String name) {
        String n = name.replace("_", "");
        if (n.equals("Ideographic")) return 0;
        if (n.equals("Alphabetic")) return 1;
        if (n.equals("Letter")) return 2;
        if (n.equals("Lowercase")) return 3;
        if (n.equals("Uppercase")) return 4;
        if (n.equals("Titlecase")) return 5;
        if (n.equals("Punctuation")) return 6;
        if (n.equals("Control")) return 7;
        if (n.equals("WhiteSpace")) return 8;
        if (n.equals("Digit")) return 9;
        if (n.equals("HexDigit")) return 10;
        if (n.equals("JoinControl")) return 11;
        if (n.equals("NoncharacterCodePoint")) return 12;
        if (n.equals("Assigned")) return 13;
        if (n.equals("Emoji")) return 14;
        if (n.equals("EmojiPresentation")) return 15;
        if (n.equals("EmojiModifier")) return 16;
        if (n.equals("EmojiModifierBase")) return 17;
        if (n.equals("EmojiComponent")) return 18;
        if (n.equals("ExtendedPictographic")) return 19;
        return -1;
    }

    static int canonMatchSeq(CharSequence s, int pos, int end, Node[] afterOut, Node first) {
        int[] want = new int[16];
        int wn = 0;
        Node cur = first;
        int flags = first.flags;
        while (cur != null && cur.kind == LIT && (cur.flags & CANON_EQ) != 0) {
            if (wn + 4 > want.length) {
                int[] a = new int[want.length * 2];
                System.arraycopy(want, 0, a, 0, wn);
                want = a;
            }
            wn += RegexTables.decompose(cur.a, want, wn);
            cur = cur.next;
        }
        afterOut[0] = cur;
        wn = canonOrder(want, wn);
        int[] got = new int[wn + 8];
        int gn = 0, i = pos;
        while (i < end && gn < got.length) {
            int c = cpAt(s, i, end);
            int n = RegexTables.decompose(c, got, gn);
            gn += n;
            i += c > 0xFFFF ? 2 : 1;
            int cn = canonOrder(got, gn);
            if (cn == wn) {
                boolean same = true;
                for (int k = 0; k < cn; k++) if (!sameChar(got[k], want[k], flags) && got[k] != want[k]) { same = false; break; }
                if (same) return i;
            }
            if (cn > wn) return -1;
            gn = cn;
        }
        return -1;
    }

    static int canonOrder(int[] a, int n) {
        // Canonical decomposition then combining-class order, Hangul already expanded.
        int[] tmp = new int[n * 3 + 4];
        int m = 0;
        for (int i = 0; i < n; i++) m += RegexTables.decompose(a[i], tmp, m);
        for (int i = 1; i < m; i++) {
            int c = tmp[i], cc = RegexTables.ccc(c), j = i;
            while (j > 0 && RegexTables.ccc(tmp[j - 1]) > cc && cc != 0) {
                tmp[j] = tmp[j - 1];
                j--;
            }
            tmp[j] = c;
        }
        for (int i = 0; i < m; i++) a[i] = tmp[i];
        return m;
    }

    static int graphemeEnd(CharSequence s, int pos, int end) {
        int c = cpAt(s, pos, end);
        int i = pos + (c > 0xFFFF ? 2 : 1);
        if (c == '\r' && i < end && s.charAt(i) == '\n') return i + 1;
        if (c == '\r' || c == '\n') return i;
        // Hangul
        while (i < end) {
            int d = cpAt(s, i, end);
            int t = RegexTables.category(d);
            boolean extend = t == 6 || t == 7 || t == 8 || d == 0x200D || d >= 0x1F3FB && d <= 0x1F3FF
                || c >= 0x1100 && c <= 0x115F && d >= 0x1161 && d <= 0x1175
                || c >= 0xAC00 && c <= 0xD7A3 && (c - 0xAC00) % 28 == 0 && d >= 0x11A8 && d <= 0x11C2
                || d >= 0x1161 && d <= 0x1175 && c >= 0x1161 && c <= 0x1175
                || d >= 0x11A8 && d <= 0x11C2 && (c >= 0x11A8 && c <= 0x11C2 || c >= 0x1161 && c <= 0x1175);
            if (!extend && !(i > pos && s.charAt(i - 1) != 0 && cpAt(s, Math.max(pos, i - 2), end) == 0x200D)) break;
            if (d == 0x200D) {
                i += d > 0xFFFF ? 2 : 1;
                if (i < end) {
                    int e = cpAt(s, i, end);
                    i += e > 0xFFFF ? 2 : 1;
                    c = e;
                    continue;
                }
                break;
            }
            if (!extend) break;
            i += d > 0xFFFF ? 2 : 1;
            c = d;
        }
        return i;
    }

    static boolean graphemeBound(CharSequence s, int pos, int low, int high) {
        if (pos <= low || pos >= high) return true;
        int i = low;
        while (i < pos) {
            int n = graphemeEnd(s, i, high);
            if (n == pos) return true;
            if (n > pos) return false;
            i = n;
        }
        return i == pos;
    }

    private static final class Compiler {
        final String s;
        final int len;
        int pos;
        int flags;
        int groups;
        int groupDepth;
        int qeRemoved;
        String[] nameKeys;
        int[] nameVals;
        int nameN;

        int findName(String name) {
            for (int i = 0; i < nameN; i++) if (nameKeys[i].equals(name)) return nameVals[i];
            return -1;
        }

        void putName(String name, int g) {
            if (nameKeys == null) {
                nameKeys = new String[4];
                nameVals = new int[4];
            } else if (nameN == nameKeys.length) {
                String[] nk = new String[nameN * 2];
                int[] nv = new int[nameN * 2];
                System.arraycopy(nameKeys, 0, nk, 0, nameN);
                System.arraycopy(nameVals, 0, nv, 0, nameN);
                nameKeys = nk;
                nameVals = nv;
            }
            nameKeys[nameN] = name;
            nameVals[nameN] = g;
            nameN++;
        }

        Compiler(String s, int flags) {
            this.s = s;
            this.len = s.length();
            this.flags = flags;
        }

        PatternSyntaxException err(String msg) {
            return new PatternSyntaxException(msg, s, pos - qeRemoved);
        }

        PatternSyntaxException err(String msg, int at) {
            return new PatternSyntaxException(msg, s, at < 0 ? at : Math.max(0, at - qeRemoved));
        }

        void skipComments() {
            if ((flags & COMMENTS) == 0) return;
            while (pos < len) {
                char c = s.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f' || c == 0x0B) {
                    pos++;
                } else if (c == '#') {
                    pos++;
                    while (pos < len && s.charAt(pos) != '\n') pos++;
                } else {
                    break;
                }
            }
        }

        int nextChar() {
            if (pos >= len) throw err("Unexpected end of pattern");
            int c = cpAt(s, pos, len);
            pos += c > 0xFFFF ? 2 : 1;
            return c;
        }

        Node compile() {
            if ((flags & LITERAL) != 0) {
                Node head = null, tail = null;
                while (pos < len) {
                    int c = nextChar();
                    Node n = lit(c);
                    if (head == null) head = tail = n;
                    else { tail.next = n; tail = n; }
                }
                Node done = new Node(DONE);
                if (head == null) return done;
                tail.next = done;
                return head;
            }
            Node r = parseAlt();
            skipComments();
            if (pos < len) {
                if (s.charAt(pos) == ')') throw err("Unmatched closing ')'", pos - 1);
                throw err("Unexpected character", pos);
            }
            return append(r, new Node(DONE));
        }

        Node lit(int c) {
            Node n = new Node(LIT);
            n.a = c;
            n.flags = flags;
            return n;
        }

        Node append(Node head, Node tail) {
            if (head == null) return tail;
            Node cur = head;
            while (cur.next != null) cur = cur.next;
            cur.next = tail;
            return head;
        }

        Node parseAlt() {
            Node first = parseSeq();
            skipComments();
            if (pos < len && s.charAt(pos) == '|') {
                pos++;
                Node b = new Node(BRANCH);
                b.child = first;
                b.alt = parseAlt();
                return b;
            }
            return first;
        }

        Node parseSeq() {
            Node head = null, tail = null;
            while (true) {
                skipComments();
                if (pos >= len) break;
                char ch = s.charAt(pos);
                if (ch == '|' || ch == ')') break;
                Node item = parseItem();
                if (item != null) {
                    if (item.kind == SEQ && item.next != null) {
                        // \Q..\E prefix nodes emitted before the last character so quantifiers bind only to the last char.
                        if (head == null) head = item.next;
                        else tail.next = item.next;
                        tail = item.next;
                        while (tail.next != null) tail = tail.next;
                        item = item.child;
                    }
                    if (head == null) head = item;
                    else tail.next = item;
                    tail = item;
                    while (tail.next != null) tail = tail.next;
                }
            }
            return head;
        }

        Node parseItem() {
            int savedFlags = flags;
            Node atom = parseAtom();
            if (atom == null) return null;
            Node prefix = null;
            if (atom.kind == SEQ && atom.next != null) {
                prefix = atom.next;
                atom = atom.child;
            }
            skipComments();
            if (pos < len) {
                char c = s.charAt(pos);
                int min = -1, max = -1;
                if (c == '*') { min = 0; max = -1; pos++; }
                else if (c == '+') { min = 1; max = -1; pos++; }
                else if (c == '?') { min = 0; max = 1; pos++; }
                else if (c == '{') {
                    int start = pos;
                    int[] mm = parseRepeat();
                    if (mm != null) {
                        min = mm[0];
                        max = mm[1];
                    } else {
                        pos = start;
                    }
                }
                if (min >= 0) {
                    if (atom.kind == ANCHOR || atom.kind == LOOK) {
                        // Match JDK: standalone anchors can be quantified only in certain cases; wrap safely
                    }
                    int mode = 0;
                    skipComments();
                    if (pos < len) {
                        char q = s.charAt(pos);
                        if (q == '?') { mode = 1; pos++; }
                        else if (q == '+') { mode = 2; pos++; }
                    }
                    if (pos < len) {
                        char d = s.charAt(pos);
                        if (d == '*' || d == '+' || d == '?') throw err("Dangling meta character '" + d + "'", pos);
                    }
                    Node qn = new Node(QUANT);
                    qn.child = atom;
                    qn.min = min;
                    qn.max = max;
                    qn.mode = mode;
                    qn.flags = savedFlags;
                    if (prefix != null) {
                        Node wrap = new Node(SEQ);
                        wrap.next = prefix;
                        wrap.child = qn;
                        return wrap;
                    }
                    return qn;
                }
            }
            if (prefix != null) {
                Node wrap = new Node(SEQ);
                wrap.next = prefix;
                wrap.child = atom;
                return wrap;
            }
            return atom;
        }

        int[] parseRepeat() {
            pos++; // '{'
            int min = readNum();
            if (min < 0) return null;
            int max = min;
            if (pos < len && s.charAt(pos) == ',') {
                pos++;
                if (pos < len && s.charAt(pos) == '}') {
                    max = -1;
                } else {
                    max = readNum();
                    if (max < 0) throw err("Unclosed counted closure");
                }
            }
            if (pos >= len || s.charAt(pos) != '}') throw err("Unclosed counted closure");
            pos++;
            if (max >= 0 && max < min) throw err("Illegal repetition range", pos - 1);
            return new int[] { min, max };
        }

        int readNum() {
            int start = pos;
            int v = 0;
            while (pos < len) {
                char c = s.charAt(pos);
                if (c < '0' || c > '9') break;
                if (v < 10000000) v = v * 10 + (c - '0');
                pos++;
            }
            return pos == start ? -1 : v;
        }

        Node parseAtom() {
            int startPos = pos;
            int c = nextChar();
            if (c == '(') return parseGroup();
            if (c == '[') return parseClass();
            if (c == '.') {
                Node n = new Node(ANY);
                n.flags = flags;
                return n;
            }
            if (c == '^' || c == '$') {
                Node n = new Node(ANCHOR);
                n.a = c;
                n.flags = flags;
                return n;
            }
            if (c == '*' || c == '+' || c == '?') {
                throw err("Dangling meta character '" + (char) c + "'", startPos);
            }
            if (c == '{') throw err("Illegal repetition", startPos + 1);
            if (c == '\\') return parseEscape(startPos);
            return lit(c);
        }

        Node parseGroup() {
            int savedFlags = flags;
            if (pos < len && s.charAt(pos) == '?') {
                pos++;
                if (pos >= len) throw err("Unknown inline modifier");
                char c = s.charAt(pos);
                if (c == ':') {
                    pos++;
                    groupDepth++;
                    Node body = parseAlt();
                    expect(')');
                    groupDepth--;
                    return body == null ? new Node(SEQ) : body;
                }
                if (c == '>') {
                    pos++;
                    Node n = new Node(ATOMIC);
                    groupDepth++;
                    n.child = parseAlt();
                    expect(')');
                    groupDepth--;
                    return n;
                }
                if (c == '=' || c == '!') {
                    pos++;
                    Node n = new Node(LOOK);
                    n.a = c == '=' ? 0 : 1;
                    groupDepth++;
                    n.child = parseAlt();
                    expect(')');
                    groupDepth--;
                    return n;
                }
                if (c == '<') {
                    pos++;
                    if (pos >= len) throw err("capturing group name does not start with a Latin letter");
                    char d = s.charAt(pos);
                    if (d == '=' || d == '!') {
                        pos++;
                        Node n = new Node(LOOK);
                        n.a = d == '=' ? 2 : 3;
                        groupDepth++;
                        n.child = parseAlt();
                        checkLookbehind(n.child, pos - 1);
                        expect(')');
                        groupDepth--;
                        return n;
                    }
                    String name = readGroupName();
                    int g = ++groups;
                    if (findName(name) >= 0) throw err("Named capturing group <" + name + "> is already defined", pos - 1);
                    putName(name, g);
                    return wrapGroup(g);
                }
                // Inline flags: (?idmsuxU-idmsuxU) or (?idmsuxU-idmsuxU:...)
                boolean neg = false;
                int f = flags;
                boolean saw = false;
                while (pos < len) {
                    c = s.charAt(pos);
                    int bit = flagBit(c);
                    if (bit != 0) {
                        f = neg ? (f & ~bit) : (f | bit);
                        saw = true;
                        pos++;
                    } else if (c == '-' && !neg) {
                        neg = true;
                        pos++;
                    } else {
                        break;
                    }
                }
                if (!saw && !neg) throw err("Unknown inline modifier");
                if (pos >= len) throw err("Unknown inline modifier");
                if (pos < len && s.charAt(pos) == ':') {
                    pos++;
                    flags = f;
                    groupDepth++;
                    Node body = parseAlt();
                    expect(')');
                    groupDepth--;
                    flags = savedFlags;
                    return body == null ? new Node(SEQ) : body;
                }
                expect(')');
                flags = f;
                return null;
            }
            int g = ++groups;
            return wrapGroup(g);
        }

        Node wrapGroup(int g) {
            Node st = new Node(GROUP_START);
            st.a = g;
            groupDepth++;
            Node body = parseAlt();
            expect(')');
            groupDepth--;
            Node en = new Node(GROUP_END);
            en.a = g;
            st.next = body == null ? en : append(body, en);
            return st;
        }

        void checkLookbehind(Node n, int at) {
            for (; n != null && n.kind != DONE; n = n.next) {
                if (n.kind == QUANT && n.max < 0) {
                    boolean bad = n.mode == 1 && n.next != null && n.next.kind != DONE;
                    if (n.child != null && n.child.kind == GROUP_START) {
                        Node inner = n.child.next;
                        if (inner != null && inner.kind == BRANCH) {
                            int mn = minLen(inner), mx = maxLen(inner);
                            if (mn != mx) bad = true;
                        }
                    }
                    if (!bad && n.child != null && n.child.kind == KIND && n.mode == 1) bad = true;
                    if (bad) throw err("Look-behind group does not have an obvious maximum length", at);
                }
                if (n.kind == BRANCH) {
                    checkLookbehind(n.child, at);
                    checkLookbehind(n.alt, at);
                } else if (n.kind == GROUP_START || n.kind == ATOMIC) {
                    checkLookbehind(n.child, at);
                }
            }
        }

        void expect(char ch) {
            skipComments();
            if (pos >= len || s.charAt(pos) != ch) throw err("Unclosed group");
            pos++;
        }

        int flagBit(char c) {
            switch (c) {
                case 'd': return UNIX_LINES;
                case 'i': return CASE_INSENSITIVE;
                case 'x': return COMMENTS;
                case 'm': return MULTILINE;
                case 's': return DOTALL;
                case 'u': return UNICODE_CASE;
                case 'U': return UNICODE_CHARACTER_CLASS;
                default: return 0;
            }
        }

        String readGroupName() {
            int start = pos;
            while (pos < len && s.charAt(pos) != '>') pos++;
            if (pos >= len) throw err("named capturing group is missing trailing '>'");
            String name = s.substring(start, pos);
            pos++;
            if (name.length() == 0) throw err("capturing group name does not start with a Latin letter", start);
            char f = name.charAt(0);
            if (!((f >= 'a' && f <= 'z') || (f >= 'A' && f <= 'Z'))) {
                throw err("capturing group name does not start with a Latin letter", start);
            }
            for (int i = 1; i < name.length(); i++) {
                char ch = name.charAt(i);
                if (!((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9'))) {
                    throw err("named capturing group is missing trailing '>'", start + i);
                }
            }
            return name;
        }

        Node parseEscape(int startPos) {
            if (pos >= len) throw err(groupDepth > 0 ? "Unclosed group" : "Unescaped trailing backslash", groupDepth > 0 ? pos + 1 : pos);
            int c = nextChar();
            switch (c) {
                case 'b': {
                    if (pos + 2 < len && s.charAt(pos) == '{' && s.charAt(pos + 1) == 'g' && s.charAt(pos + 2) == '}') {
                        pos += 3;
                        Node n = new Node(GB);
                        n.flags = flags;
                        return n;
                    }
                    Node n = new Node(ANCHOR);
                    n.a = c;
                    n.flags = flags;
                    return n;
                }
                case 'B': case 'A': case 'z': case 'Z': case 'G': {
                    Node n = new Node(ANCHOR);
                    n.a = c;
                    n.flags = flags;
                    return n;
                }
                case 'X': {
                    Node n = new Node(GRAPHEME);
                    n.flags = flags;
                    return n;
                }
                case 'p': case 'P':
                    return parseProp(c == 'P', startPos);
                case 'N':
                    Fail.unsupported("not supported yet: \\N{..}");
                    return null;
                case 'd': case 'D': case 's': case 'S': case 'w': case 'W':
                case 'h': case 'H': case 'v': case 'V': {
                    Node n = new Node(KIND);
                    n.a = c;
                    n.flags = flags;
                    return n;
                }
                case 'R': {
                    Node n = new Node(LINEBREAK);
                    n.flags = flags;
                    return n;
                }
                case 'k': {
                    if (pos >= len || s.charAt(pos) != '<') throw err("\\k is not followed by '<' for named capturing group");
                    pos++;
                    String name = readGroupName();
                    int idx = findName(name);
                    if (idx < 0) throw err("named capturing group <" + name + "> does not exist", pos - 1);
                    Node n = new Node(BACKREF);
                    n.a = idx;
                    n.flags = flags;
                    return n;
                }
                case 'Q': {
                    qeRemoved += 2;
                    Node head = null, tail = null, prev = null;
                    while (pos < len) {
                        if (s.charAt(pos) == '\\' && pos + 1 < len && s.charAt(pos + 1) == 'E') {
                            pos += 2;
                            qeRemoved += 2;
                            break;
                        }
                        Node ch = lit(nextChar());
                        if (prev != null) {
                            if (head == null) head = tail = prev;
                            else { tail.next = prev; tail = prev; }
                        }
                        prev = ch;
                    }
                    if (prev == null) return null;
                    if (head == null) return prev;
                    Node wrap = new Node(SEQ);
                    wrap.next = head;
                    wrap.child = prev;
                    return wrap;
                }
                case '1': case '2': case '3': case '4': case '5':
                case '6': case '7': case '8': case '9': {
                    int ref = c - '0';
                    while (pos < len) {
                        char d = s.charAt(pos);
                        if (d < '0' || d > '9') break;
                        int next = ref * 10 + (d - '0');
                        if (next > groups) break;
                        ref = next;
                        pos++;
                    }
                    Node n = new Node(BACKREF);
                    n.a = ref;
                    n.flags = flags;
                    return n;
                }
                default:
                    return lit(maybePair(escapeChar(c)));
            }
        }

        int escapeChar(int c) {
            switch (c) {
                case 't': return '\t';
                case 'n': return '\n';
                case 'r': return '\r';
                case 'f': return '\f';
                case 'a': return 0x07;
                case 'e': return 0x1B;
                case '0': {
                    int v = 0, count = 0;
                    while (count < 3 && pos < len) {
                        char d = s.charAt(pos);
                        if (d < '0' || d > '7') break;
                        int nv = (v << 3) | (d - '0');
                        if (nv > 0377) break;
                        v = nv;
                        pos++;
                        count++;
                    }
                    if (count == 0) throw err("Illegal octal escape sequence");
                    return v;
                }
                case 'x': {
                    if (pos < len && s.charAt(pos) == '{') {
                        int open = pos;
                        pos++;
                        int v = 0, count = 0;
                        while (pos < len && s.charAt(pos) != '}') {
                            int d = Character.digit(s.charAt(pos++), 16);
                            if (d < 0) throw err("Illegal hexadecimal escape sequence", open);
                            v = (v << 4) | d;
                            count++;
                        }
                        if (count == 0) throw err("Illegal hexadecimal escape sequence", open);
                        if (pos >= len) throw err("Unclosed hexadecimal escape sequence");
                        pos++;
                        if (v > 0x10FFFF) throw err("Hexadecimal codepoint is too big", pos - 2);
                        return v;
                    }
                    return readHex(2);
                }
                case 'u':
                    return readHex(4);
                case 'c':
                    if (pos >= len) throw err("Illegal control escape sequence", pos - 1);
                    return s.charAt(pos++) ^ 64;
                default:
                    if (c < 128 && Character.isLetterOrDigit(c)) {
                        throw err("Illegal/unsupported escape sequence", pos - 1);
                    }
                    return c;
            }
        }

        int maybePair(int c) {
            if (!Character.isHighSurrogate((char) c)) return c;
            int saved = pos;
            if (pos + 1 < len && s.charAt(pos) == '\\') {
                int kind = s.charAt(pos + 1);
                if (kind == 'u' || kind == 'x') {
                    pos += 2;
                    int d = kind == 'u' ? readHex(4) : escapeChar('x');
                    if (d >= 0xDC00 && d <= 0xDFFF) return Character.toCodePoint((char) c, (char) d);
                }
            }
            pos = saved;
            return c;
        }

        int readEscapedOrChar() {
            int c = nextChar();
            if (c == '\\') {
                int e = nextChar();
                return maybePair(escapeChar(e));
            }
            return c;
        }

        int readHex(int n) {
            int v = 0;
            for (int i = 0; i < n; i++) {
                if (pos >= len) throw err(n == 4 ? "Illegal Unicode escape sequence" : "Illegal hexadecimal escape sequence");
                int d = Character.digit(s.charAt(pos++), 16);
                if (d < 0) throw err(n == 4 ? "Illegal Unicode escape sequence" : "Illegal hexadecimal escape sequence");
                v = (v << 4) | d;
            }
            return v;
        }

        Node parseProp(boolean neg, int startPos) {
            String name;
            if (pos < len && s.charAt(pos) == '{') {
                pos++;
                int start = pos;
                while (pos < len && s.charAt(pos) != '}') pos++;
                if (pos >= len) throw err("Unclosed character family", pos);
                name = s.substring(start, pos);
                pos++;
                if (name.length() == 0) throw err("Empty character family", pos - 1);
            } else if (pos < len) {
                name = s.substring(pos, pos + 1);
                pos++;
            } else throw err("Unknown character property name {\0}", pos);
            Node n = resolveProp(name, startPos);
            n.negated = neg;
            return n;
        }

        Node resolveProp(String name, int startPos) {
            Node n = new Node(PROP);
            n.flags = flags;
            String raw = name;
            if (name.startsWith("Is") || name.startsWith("In") || name.startsWith("is") || name.startsWith("in")) {
                // prefixes handled below
            }
            int eq = name.indexOf('=');
            String key = eq < 0 ? "" : name.substring(0, eq).toLowerCase();
            String val = eq < 0 ? name : name.substring(eq + 1);
            if (eq >= 0) {
                if (key.equals("gc") || key.equals("general_category")) {
                    int id = categoryId(val);
                    if (id == -10) throw err("Unknown character property name {" + raw + "}", pos - 1);
                    n.a = 3; n.b = id; return n;
                }
                if (key.equals("sc") || key.equals("script")) {
                    int id = RegexTables.scriptId(val);
                    if (id < 0) throw err("Unknown character property name {" + raw + "}", pos - 1);
                    n.a = 4; n.b = id; return n;
                }
                if (key.equals("blk") || key.equals("block")) {
                    int id = RegexTables.blockId(val);
                    if (id < 0) throw err("Unknown character property name {" + raw + "}", pos - 1);
                    n.a = 5; n.b = id; return n;
                }
                throw err("Unknown character property name {" + raw + "}", pos - 1);
            }
            int posix = posixId(name);
            if (posix >= 0) { n.a = 0; n.b = posix; return n; }
            if (name.startsWith("java")) {
                int id = javaId(name);
                if (id >= 0) { n.a = 1; n.b = id; return n; }
            }
            int cat = categoryId(name);
            if (cat != -10) { n.a = 3; n.b = cat; return n; }
            if (name.startsWith("Is") || name.startsWith("In")) {
                String rest = name.substring(2);
                if (name.startsWith("In")) {
                    int id = RegexTables.blockId(rest);
                    if (id >= 0) { n.a = 5; n.b = id; return n; }
                } else {
                    int b = binaryId(rest);
                    if (b >= 0) { n.a = 2; n.b = b; return n; }
                    int sc = RegexTables.scriptId(rest);
                    if (sc >= 0) { n.a = 4; n.b = sc; return n; }
                    int c = categoryId(rest);
                    if (c != -10) { n.a = 3; n.b = c; return n; }
                    posix = posixId(rest);
                    if (posix >= 0) { n.a = 0; n.b = posix; return n; }
                }
            }
            throw err("Unknown character property name {" + raw + "}", pos - 1);
        }

        Node parseClass() {
            return parseClassBody(false);
        }

        Node parseClassBody(boolean tail) {
            Node n = new Node(CLASS);
            n.flags = flags;
            if (!tail && pos < len && s.charAt(pos) == '^') {
                n.negated = true;
                pos++;
            }
            int[] ranges = new int[tail ? 8 : 16];
            int rn = 0;
            ArrayList<Node> subs = null;
            Node interTail = null;
            boolean first = !tail;
            while (pos < len) {
                char ch = s.charAt(pos);
                if (tail && (ch == ']' || (ch == '&' && pos + 1 < len && s.charAt(pos + 1) == '&')) || !tail && !first && ch == ']') {
                    if (!tail) pos++;
                    int[] r = new int[rn];
                    System.arraycopy(ranges, 0, r, 0, rn);
                    n.ranges = r;
                    if (subs != null) n.classNodes = subs.toArray(new Node[0]);
                    return n;
                }
                first = false;
                if (ch == '[') {
                    pos++;
                    if (subs == null) subs = new ArrayList<>();
                    subs.add(parseClass());
                    continue;
                }
                if (!tail && ch == '&' && pos + 1 < len && s.charAt(pos + 1) == '&') {
                    pos += 2;
                    Node rhs = parseClassBody(true);
                    if (interTail == null) n.alt = interTail = rhs;
                    else { interTail.alt = rhs; interTail = rhs; }
                    continue;
                }
                int lo = nextChar();
                if (lo == '\\') {
                    int e = nextChar();
                    if (e == 'd' || e == 'D' || e == 's' || e == 'S' || e == 'w' || e == 'W'
                        || e == 'h' || e == 'H' || e == 'v' || e == 'V') {
                        ranges = grow(ranges, rn + 2);
                        ranges[rn++] = -1;
                        ranges[rn++] = e;
                        continue;
                    }
                    if (e == 'p' || e == 'P') {
                        if (subs == null) subs = new ArrayList<>();
                        Node p = parseProp(e == 'P', pos);
                        Node cl = new Node(CLASS);
                        cl.classNodes = new Node[] { p };
                        cl.flags = flags;
                        subs.add(cl);
                        continue;
                    }
                    lo = maybePair(escapeChar(e));
                }
                int hi = lo;
                if (pos < len && s.charAt(pos) == '-') {
                    if (pos + 1 >= len) throw err("Illegal character range", pos + 1);
                    if (s.charAt(pos + 1) != ']') {
                        pos++;
                        hi = readEscapedOrChar();
                        if (hi < lo) throw err("Illegal character range", pos - 1);
                    }
                }
                ranges = grow(ranges, rn + 2);
                ranges[rn++] = lo;
                ranges[rn++] = hi;
            }
            throw err("Unclosed character class", pos - 1);
        }

        private static int[] grow(int[] a, int need) {
            if (need <= a.length) return a;
            int[] b = new int[Math.max(a.length * 2, need)];
            System.arraycopy(a, 0, b, 0, a.length);
            return b;
        }
    }
}
