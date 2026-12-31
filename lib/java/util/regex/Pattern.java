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

    // How a repeated part runs. TIGHT: one character after the other. ONCE: each round is a match of its own that is never entered again,
    // MAYBE the same for `?`. LOOP: every round can be entered again.
    static final int TIGHT = 0, ONCE = 1, MAYBE = 2, LOOP = 3;
    // How one character is read where a region cuts a pair. WHOLE: past the end. UNIT: only its first half. TEXT: past the end, if it is right at all.
    // CLUSTER: with its marks, for CANON_EQ.
    static final int WHOLE = 0, UNIT = 1, TEXT = 2, CLUSTER = 3;

    static final class Node {
        final int kind;
        int a, b, min, max, mode, form, flags;
        Node next, child, alt;
        int[] ranges;
        Node[] classNodes;
        boolean negated;

        Node(int kind) {
            this.kind = kind;
        }

        Node(int kind, int a, int flags) {
            this.kind = kind;
            this.a = a;
            this.flags = flags;
        }
    }

    final String regex;
    final int flags;
    final Node root;
    final int groupCount;
    final int minLen;
    final boolean pairs;
    // How many loops remember where they failed. Node.b is the number of such a loop, from 1.
    final int memos;
    final String[] nameKeys;
    final int[] nameVals;
    private Map<String, Integer> namedMap;

    private Pattern(String regex, int flags) {
        if (regex == null) Fail.nothing("regex");
        if ((flags & ~ALL_FLAGS) != 0) Fail.argument("Unknown flag 0x" + Integer.toHexString(flags));
        if ((flags & UNICODE_CHARACTER_CLASS) != 0) flags |= UNICODE_CASE;
        this.regex = regex;
        Compiler c = new Compiler(regex, flags);
        this.root = c.compile();
        this.flags = c.flags;
        this.groupCount = c.groups;
        this.minLen = c.shortest(root);
        this.pairs = c.pairs;
        this.memos = c.backrefs ? 0 : c.loopN;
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
            case 's': case 'S': is = uni ? RegexTables.posix(12, c, true) : (c == ' ' || c == '\t' || c == '\n' || c == '\f' || c == '\r' || c == 0x0B); break;
            case 'w': case 'W': is = uni ? RegexTables.word(c) : c == '_' || RegexTables.posix(5, c, false); break;
            case 'h': case 'H': is = c == ' ' || c == '\t' || c == 0xA0 || c == 0x1680 || c == 0x180E || (c >= 0x2000 && c <= 0x200A) || c == 0x202F || c == 0x205F || c == 0x3000; break;
            case 'v': case 'V': is = (c >= 0x0A && c <= 0x0D) || c == 0x85 || c == 0x2028 || c == 0x2029; break;
            default: is = false;
        }
        return is == (kind >= 'a');
    }

    static boolean single(Node n) {
        return n.next == null && (n.kind >= LIT && n.kind <= CLASS || n.kind == PROP);
    }

    static int fold(int c) {
        return Character.toLowerCase(Character.toUpperCase(c));
    }

    static int asciiFold(int c) {
        return c >= 'A' && c <= 'Z' ? c + 32 : c;
    }

    static boolean sameChar(int a, int b, int flags) {
        return a == b || (flags & CASE_INSENSITIVE) != 0 && ((flags & UNICODE_CASE) != 0 ? fold(a) == fold(b) : asciiFold(a) == asciiFold(b));
    }

    static boolean is(Node n, int c) {
        switch (n.kind) {
            case LIT: return sameChar(n.a, c, n.flags);
            case ANY: return (n.flags & DOTALL) != 0 || !isLineTerm(c, n.flags);
            case KIND: return isKind(n.a, c, n.flags);
            case CLASS: return inClass(n, c, n.flags);
            default: return inProp(n, c);
        }
    }

    static boolean inClass(Node n, int c, int flags) {
        boolean match = false;
        int[] r = n.ranges;
        for (int i = 0; i < r.length && !match; i += 2) {
            int lo = r[i], hi = r[i + 1];
            if (lo == -1) match = isKind(hi, c, flags);
            else if (lo == hi) match = sameChar(lo, c, flags);
            else if (c >= lo && c <= hi) match = true;
            else if ((flags & CASE_INSENSITIVE) != 0) {
                boolean all = (flags & UNICODE_CASE) != 0;
                int up = all ? Character.toUpperCase(c) : c >= 'a' && c <= 'z' ? c - 32 : c, low = all ? Character.toLowerCase(up) : asciiFold(c);
                match = up >= lo && up <= hi || low >= lo && low <= hi;
            }
        }
        if (n.classNodes != null) {
            for (int i = 0; i < n.classNodes.length && !match; i++) match = is(n.classNodes[i], c);
        }
        if (n.alt != null) match = match && is(n.alt, c);
        return match != n.negated;
    }

    static boolean inProp(Node n, int c) {
        int a = n.a, b = n.b;
        boolean uni = (n.flags & UNICODE_CHARACTER_CLASS) != 0, yes;
        // Without regard to case, each of the lower, upper and title case properties is all three.
        if ((n.flags & CASE_INSENSITIVE) != 0 && (a == 3 ? b >= 1 && b <= 3 : a == 2 ? b >= 3 && b <= 5 : a == 1 ? b <= 2 : a == 0 && b <= 1)) {
            yes = a == 3 ? inCategory(-2, c) : a == 0 && !uni ? RegexTables.posix(3, c, false)
                : Character.isLowerCase(c) || Character.isUpperCase(c) || RegexTables.category(c) == 3;
            return yes != n.negated;
        }
        switch (a) {
            case 0: yes = RegexTables.posix(b, c, uni); break;
            case 1: yes = RegexTables.javaProp(b, c); break;
            case 2: yes = RegexTables.binary(b, c); break;
            case 3: yes = inCategory(b, c); break;
            case 4: yes = RegexTables.script(c) == b; break;
            default: yes = RegexTables.block(c) == b; break;
        }
        return yes != n.negated;
    }

    static boolean inCategory(int id, int c) {
        int t = RegexTables.category(c);
        if (id == -11) return t >= 1 && t <= 5;
        if (id == -2) return t >= 1 && t <= 3;
        if (id == -3) return t >= 1 && t <= 5 || t == 9;
        if (id == -4) return t >= 6 && t <= 8;
        if (id == -5) return t >= 9 && t <= 11;
        if (id == -6) return t >= 20 && t <= 24 || t == 29 || t == 30;
        if (id == -7) return t >= 25 && t <= 28;
        if (id == -8) return t >= 12 && t <= 14;
        if (id == -9) return t == 0 || t == 15 || t == 16 || t == 18 || t == 19;
        if (id == -12) return c < 256;
        return t == id || id == -13;
    }

    // The place of a name in a list with single blanks, or -1.
    static int place(String names, String name) {
        int id = 0, i = 0;
        while (true) {
            int end = names.indexOf(' ', i);
            if (end < 0) end = names.length();
            if (names.substring(i, end).equals(name)) return id;
            if (end == names.length()) return -1;
            i = end + 1;
            id++;
        }
    }

    private static final class Compiler {
        final String shown;
        int[] p;
        int len;
        int pos;
        int flags;
        int groups;
        String[] nameKeys;
        int[] nameVals;
        int nameN;
        // The pattern has something outside the first 65,536 characters, so a search steps over whole pairs.
        boolean pairs;
        // The open-ended greedy loops that are in no other repeated group.
        Node[] loops = new Node[4];
        int loopN;
        boolean backrefs;
        // The pattern ends in the middle of an escape.
        boolean slash;
        // Whether the item just read was a group, and its number if it has one.
        boolean grouped;
        int own;

        int findName(String name) {
            for (int i = 0; i < nameN; i++) if (nameKeys[i].equals(name)) return nameVals[i];
            return -1;
        }

        void putName(String name, int g) {
            if (nameKeys == null) {
                nameKeys = new String[4];
                nameVals = new int[4];
            } else if (nameN == nameKeys.length) {
                nameKeys = Arrays.copyOf(nameKeys, nameN * 2);
                nameVals = Arrays.copyOf(nameVals, nameN * 2);
            }
            nameKeys[nameN] = name;
            nameVals[nameN] = g;
            nameN++;
        }

        Compiler(String s, int flags) {
            boolean literal = (flags & LITERAL) != 0;
            if ((flags & CANON_EQ) != 0 && !literal) s = RegexText.spellings(s);
            shown = s;
            this.flags = flags;
            p = new int[s.length()];
            for (int i = 0; i < s.length(); len++) {
                int c = p[len] = cpAt(s, i, s.length());
                if (wide(c)) pairs = true;
                i += Character.charCount(c);
            }
            if (!literal) unquote();
        }

        static boolean wide(int c) {
            return c > 0xFFFF || c >> 11 == 27;
        }

        static boolean word(int c) {
            return c >= '0' && c <= '9' || (c | 32) >= 'a' && (c | 32) <= 'z';
        }

        // Writes \Q..\E with single escapes. The places in error messages count these.
        void unquote() {
            int i = 0;
            while (i < len && !(p[i] == '\\' && at(i + 1) == 'Q')) i += p[i] == '\\' ? 2 : 1;
            if (i >= len) return;
            int[] out = new int[i + (len - i) * 3];
            System.arraycopy(p, 0, out, 0, i);
            int n = i;
            boolean in = false, start = false;
            while (i < len) {
                int c = p[i++], d = at(i);
                if (!in) {
                    if (c == '\\' && d == 'Q') {
                        in = start = true;
                        i++;
                        continue;
                    }
                    out[n++] = c;
                    if (c == '\\' && i < len) out[n++] = p[i++];
                    continue;
                }
                if (c == '\\' && d == 'E') {
                    in = false;
                    i++;
                    continue;
                }
                if (c < 128 && !word(c)) out[n++] = '\\';
                else if (start && c <= '9') {
                    out[n++] = '\\';
                    out[n++] = 'x';
                    out[n++] = '3';
                }
                start = false;
                out[n++] = c;
            }
            p = out;
            len = n;
        }

        PatternSyntaxException err(String msg) {
            return err(msg, pos);
        }

        PatternSyntaxException err(String msg, int at) {
            return new PatternSyntaxException(msg, shown, at);
        }

        int at(int i) {
            return i < len ? p[i] : -1;
        }

        // The next character, after blanks and comments if the pattern may have them. -1 at the end.
        int peek() {
            while ((flags & COMMENTS) != 0 && pos < len) {
                int c = p[pos];
                if (c == '#') {
                    while (pos < len && !isLineTerm(p[pos], flags)) pos++;
                } else if (c == ' ' || c >= 9 && c <= 13) {
                    pos++;
                } else {
                    break;
                }
            }
            return at(pos);
        }

        boolean accept(int c) {
            if (peek() != c) return false;
            pos++;
            return true;
        }

        int read() {
            int c = peek();
            pos++;
            return c;
        }

        Node compile() {
            if ((flags & LITERAL) != 0) {
                Node head = new Node(SEQ), tail = head;
                while (pos < len) tail = tail.next = text(lit(p[pos++]));
                tail.next = new Node(DONE);
                return head.next;
            }
            Node r = append(parseAlt(), new Node(DONE));
            if (peek() == ')') throw err("Unmatched closing ')'", pos - 1);
            if (pos > len) throw err(slash ? "Unescaped trailing backslash" : "Unexpected internal error", pos - 1);
            return r;
        }

        Node lit(int c) {
            Node n = new Node(LIT, c, flags);
            int both = CASE_INSENSITIVE | UNICODE_CASE;
            n.mode = wide(c) || (flags & both) == both && fold(c) != Character.toUpperCase(c) ? WHOLE : UNIT;
            return n;
        }

        // One of several characters in a row.
        static Node text(Node n) {
            n.mode = wide(n.a) ? TEXT : UNIT;
            return n;
        }

        Node append(Node head, Node tail) {
            if (head == null) return tail;
            Node cur = head;
            while (cur.next != null) cur = cur.next;
            cur.next = tail;
            return head;
        }

        // Bound recursive groups, alternatives and nested character classes before the Wasm stack runs out.
        int depth;

        void enter() {
            if (++depth > 512) throw err("Stack overflow during pattern compilation");
        }

        Node parseAlt() {
            enter();
            Node first = parseSeq();
            if (accept('|')) {
                Node b = new Node(BRANCH);
                b.child = first;
                b.alt = parseAlt();
                first = b;
            }
            depth--;
            return first;
        }

        Node parseSeq() {
            Node head = null, tail = null, before = null;
            boolean alone = false;
            while (true) {
                int c = peek();
                Node item = c < 0 || c == '|' || c == ')' ? null : parseItem();
                boolean lone = item != null && item.kind == LIT && !grouped;
                if (lone && before != null) {
                    text(before);
                    text(item);
                    alone = false;
                } else {
                    if (alone && before.mode == WHOLE) pairs = true;
                    alone = lone;
                }
                before = lone ? item : null;
                if (item == null) {
                    if (c < 0 || c == '|' || c == ')') return head;
                    continue;
                }
                if (head == null) head = item;
                else tail.next = item;
                tail = item;
                while (tail.next != null) tail = tail.next;
            }
        }

        boolean counted() {
            int d = at(pos + 1);
            return peek() == '{' && d >= '0' && d <= '9';
        }

        Node parseItem() {
            grouped = false;
            int before = loopN;
            Node atom = counted() ? new Node(SEQ) : parseAtom();
            if (atom == null) return null;
            boolean group = grouped;
            int c = peek(), min = 0, max = -1;
            if (counted()) {
                pos++;
                min = max = readNum();
                if (at(pos) == ',') {
                    pos++;
                    max = at(pos) == '}' ? -1 : readNum();
                }
                if (at(pos) != '}') throw err("Unclosed counted closure");
                if (max >= 0 && max < min) throw err("Illegal repetition range");
            } else if (c == '+') min = 1;
            else if (c == '?') max = 1;
            else if (c != '*') return atom;
            boolean maybe = min == 0 && max == 1;
            pos++;
            int d = peek(), mode = d == '?' ? 1 : d == '+' ? 2 : 0;
            if (mode != 0) pos++;
            // A count after a count repeats nothing at all: it is the next item.
            d = peek();
            if (d == '*' || d == '+' || d == '?') return parseAtom();
            grouped = false;
            if (group) while (loopN > before) loops[--loopN].b = 0;
            if (group && maybe && mode < 2) {
                Node b = new Node(BRANCH);
                if (mode == 0) b.child = atom;
                else b.alt = atom;
                return b;
            }
            Node q = new Node(QUANT, group ? own : 0, 0);
            q.child = atom;
            q.min = min;
            q.max = max;
            q.mode = mode;
            boolean one = !group && single(atom);
            if (one && atom.kind != ANY && atom.mode == WHOLE) pairs = true;
            q.form = one && mode == 0 && max < 0 && atom.mode != CLUSTER ? TIGHT : maybe ? MAYBE : !group ? ONCE : mode == 2 || fixed(atom) ? ONCE : LOOP;
            if (q.form == LOOP && mode == 0 && max < 0) {
                if (loopN == loops.length) loops = Arrays.copyOf(loops, loopN * 2);
                loops[loopN++] = q;
                q.b = loopN;
            }
            return q;
        }

        int readNum() {
            int v = 0;
            while (true) {
                int d = at(pos) - '0';
                if (d < 0 || d > 9) return v;
                if (v > (Integer.MAX_VALUE - d) / 10) throw err("Illegal repetition range");
                v = v * 10 + d;
                pos++;
            }
        }

        Node parseAtom() {
            int startPos = pos, c = p[pos++];
            switch (c) {
                case '(': return parseGroup();
                case '[': return classMode(parseClass(false));
                case '.': return new Node(ANY, 0, flags);
                case '^': case '$': return new Node(ANCHOR, c, flags);
                case '*': case '+': case '?':
                    peek();
                    throw err("Dangling meta character '" + (char) c + "'", pos - 1);
                case '{': throw err("Illegal repetition", startPos + 1);
                case '\\': return parseEscape();
                default: return lit(c);
            }
        }

        void close() {
            if (!accept(')')) throw err("Unclosed group");
        }

        Node parseGroup() {
            int savedFlags = flags, g = 0;
            grouped = false;
            if (accept('?')) {
                int c = read();
                Node n = null;
                if (c == '>') n = new Node(ATOMIC);
                else if (c == '=' || c == '!') n = new Node(LOOK, c == '=' ? 0 : 1, 0);
                else if (c == '<') {
                    int d = at(pos);
                    if (d == '=' || d == '!') {
                        n = new Node(LOOK, d == '=' ? 2 : 3, 0);
                        for (int i = pos++; i < len; i++) if (wide(p[i])) n.mode = 1;
                    } else {
                        String name = readGroupName();
                        if (findName(name) >= 0) throw err("Named capturing group <" + name + "> is already defined", pos - 1);
                        putName(name, g = ++groups);
                    }
                } else if (c != ':') {
                    int start = --pos;
                    boolean on = true;
                    while (true) {
                        c = peek();
                        int bit = "dixmsuUc".indexOf(c);
                        if (c < 0 || bit < 0) {
                            if (c != '-' || !on) break;
                            on = false;
                        } else {
                            bit = "\001\002\004\010\040\100\u0100\u0080".charAt(bit);
                            if (bit == UNICODE_CHARACTER_CLASS) bit |= UNICODE_CASE;
                            flags = on ? flags | bit : flags & ~bit;
                        }
                        pos++;
                    }
                    pos++;
                    if (c == ')') return null;
                    if (c != ':') throw err(pos == start + 1 && (c == '$' || c == '@') ? "Unknown group type" : "Unknown inline modifier", pos - 1);
                }
                if (n != null) {
                    n.child = parseAlt();
                    if (n.a >= 2) {
                        shortest(n.child);
                        if (!known) throw err("Look-behind group does not have an obvious maximum length", pos - 1);
                        n.min = least;
                        n.max = most;
                    }
                    close();
                    flags = savedFlags;
                    grouped = false;
                    return n;
                }
            } else {
                g = ++groups;
            }
            Node body = parseAlt();
            close();
            flags = savedFlags;
            grouped = true;
            own = g;
            // A search looks at one place only if the pattern itself starts with ^ or \A, not a group in it.
            if (g == 0 && body != null && body.kind != ANCHOR) return body;
            Node st = new Node(g == 0 ? SEQ : GROUP_START, g, 0);
            if (g == 0) {
                st.next = body;
                return st;
            }
            st.next = append(body, new Node(GROUP_END, g, 0));
            return st;
        }

        // What is known of a part: its least and most characters, whether there is a most, and whether it can match in one way only.
        // The JDK stops adding at a LOOP and lets sums run over; both can be seen in what a search tries.
        int least, most;
        boolean known, sure;

        int shortest(Node n) {
            least = most = 0;
            known = sure = true;
            study(n);
            return least;
        }

        boolean fixed(Node n) {
            shortest(n);
            return sure;
        }

        void study(Node n) {
            for (; n != null; n = n.next) {
                int min = least, max = most;
                switch (n.kind) {
                    case LIT: case ANY: case KIND: case CLASS: case PROP:
                        least++;
                        // The JDK forgets the most for these, as for \X.
                        if (n.mode == CLUSTER) sure = false;
                        else most++;
                        break;
                    case LINEBREAK:
                        least++;
                        most += 2;
                        break;
                    case GRAPHEME:
                        least++;
                        sure = false;
                        break;
                    case BACKREF:
                        known = false;
                        break;
                    case ATOMIC:
                        study(n.child);
                        break;
                    case BRANCH: {
                        least = most = 0;
                        study(n.child);
                        int l = least, m = most;
                        least = most = 0;
                        study(n.alt);
                        l = min + Math.min(l, least);
                        m = max + Math.max(-1, Math.max(m, most));
                        least = most = 0;
                        study(n.next);
                        least += l;
                        most += m;
                        sure = false;
                        return;
                    }
                    case QUANT: {
                        if (n.form == LOOP) {
                            known = sure = false;
                            return;
                        }
                        int times = n.max < 0 ? Integer.MAX_VALUE : n.max;
                        if (n.form == TIGHT) {
                            least += n.min;
                            most += times;
                            sure = false;
                            break;
                        }
                        if (n.form == MAYBE) {
                            study(n.child);
                            least = min;
                            sure = false;
                            break;
                        }
                        least = most = 0;
                        study(n.child);
                        least = min + n.min * least;
                        most = max + times * most;
                        if (most < max) known = false;
                        if (n.min != n.max) sure = false;
                        break;
                    }
                    default:
                        break;
                }
            }
        }

        String readGroupName() {
            StringBuilder b = new StringBuilder();
            int c = read();
            if (!word(c) || c <= '9') throw err("capturing group name does not start with a Latin letter", pos - 1);
            do {
                b.append((char) c);
                c = read();
            } while (word(c));
            if (c != '>') throw err("named capturing group is missing trailing '>'", pos - 1);
            return b.toString();
        }

        Node parseEscape() {
            int c = at(pos++);
            // An open group is the first complaint, so compile() looks at this one.
            if (c < 0) {
                slash = true;
                return lit(0);
            }
            switch (c) {
                case 'b':
                    if (peek() == '{' && at(pos + 1) == 'g') {
                        pos += 2;
                        if (!accept('}')) throw err("Illegal/unsupported escape sequence");
                        return new Node(GB);
                    }
                    return new Node(ANCHOR, c, flags);
                case 'B': case 'A': case 'z': case 'Z': case 'G':
                    return new Node(ANCHOR, c, flags);
                case 'X':
                    return new Node(GRAPHEME);
                case 'R':
                    return new Node(LINEBREAK);
                case 'k': {
                    if (!accept('<')) throw err("\\k is not followed by '<' for named capturing group");
                    String name = readGroupName();
                    int idx = findName(name);
                    if (idx < 0) throw err("named capturing group <" + name + "> does not exist", pos - 1);
                    return backref( idx, flags);
                }
                default:
                    break;
            }
            if (c >= '1' && c <= '9') {
                int ref = c - '0';
                while (true) {
                    int d = peek() - '0';
                    if (d < 0 || d > 9 || ref * 10 + d > groups) return backref( ref, flags);
                    ref = ref * 10 + d;
                    pos++;
                }
            }
            Node n = set(c);
            return n != null ? classMode(n) : lit(escapeChar(c));
        }

        Node backref(int g, int flags) {
            backrefs = true;
            return new Node(BACKREF, g, flags);
        }

        // \d, \p{..} and the like, or null if the letter is not one of them.
        Node set(int c) {
            if (c == 'p' || c == 'P') return parseProp(c == 'P');
            return c < 128 && "dDsSwWhHvV".indexOf(c) >= 0 ? new Node(KIND, c, flags) : null;
        }

        int escapeChar(int c) {
            switch (c) {
                case 't': return '\t';
                case 'n': return '\n';
                case 'r': return '\r';
                case 'f': return '\f';
                case 'a': return 7;
                case 'e': return 27;
                case '0': {
                    int v = 0, count = 0;
                    while (count < 3) {
                        int d = peek() - '0';
                        if (d < 0 || d > 7 || v * 8 + d > 255) break;
                        v = v * 8 + d;
                        pos++;
                        count++;
                    }
                    if (count == 0) throw err("Illegal octal escape sequence");
                    return v;
                }
                case 'x': {
                    if (!accept('{')) return hex(2, "Illegal hexadecimal escape sequence");
                    int v = 0;
                    if (Character.digit(peek(), 16) < 0) throw err("Illegal hexadecimal escape sequence", pos - 1);
                    while (true) {
                        int d = Character.digit(peek(), 16);
                        if (d < 0) break;
                        v = v * 16 + d;
                        if (v > 0x10FFFF) throw err("Hexadecimal codepoint is too big");
                        pos++;
                    }
                    if (!accept('}')) throw err("Unclosed hexadecimal escape sequence");
                    return v;
                }
                case 'u': {
                    int v = hex(4, "Illegal Unicode escape sequence"), saved = pos;
                    if (v >> 10 == 54 && at(pos) == '\\' && at(pos + 1) == 'u') {
                        pos += 2;
                        int d = hex(4, "Illegal Unicode escape sequence");
                        if (d >> 10 == 55) return Character.toCodePoint((char) v, (char) d);
                        pos = saved;
                    }
                    return v;
                }
                case 'c':
                    if (pos >= len) throw err("Illegal control escape sequence", pos - 1);
                    return read() ^ 64;
                case 'N': {
                    if (!accept('{')) throw err("Illegal character name escape sequence");
                    int i = pos;
                    while (i < len && p[i] != '}') i++;
                    if (i == len) throw err("Unclosed character name escape sequence", Math.max(pos, i - 1));
                    Fail.unsupported("not supported yet: \\N{..}");
                    return 0;
                }
                default:
                    if (word(c)) throw err("Illegal/unsupported escape sequence", pos - 1);
                    return c;
            }
        }

        int hex(int n, String msg) {
            int v = 0;
            while (n-- > 0) {
                int d = Character.digit(peek(), 16);
                if (d < 0) throw err(msg);
                v = v * 16 + d;
                pos++;
            }
            return v;
        }

        Node parseProp(boolean neg) {
            String name;
            int c = read();
            if (c == '{') {
                peek();
                int start = pos;
                while (peek() >= 0 && p[pos] != '}') pos++;
                if (pos >= len) throw err("Unclosed character family");
                name = new String(p, start, pos - start);
                if (name.length() == 0) throw err("Empty character family");
                pos++;
            } else {
                name = c < 0 ? "\0" : Character.toString(c);
            }
            Node n = new Node(PROP);
            n.flags = flags;
            n.negated = neg;
            if (neg) pairs = true;
            if (!resolve(n, name)) throw err("Unknown character property name {" + name + "}", pos - 1);
            return n;
        }

        boolean property(Node n, int kind, int id) {
            n.a = kind;
            n.b = id;
            return id != -1;
        }

        // The names that need no `Is`.
        boolean plain(Node n, String name) {
            if (property(n, 0, place("Lower Upper ASCII Alpha Digit Alnum Punct Graph Print Blank Cntrl XDigit Space", name))
                || property(n, 3, place("Cn Lu Ll Lt Lm Lo Mn Me Mc Nd Nl No Zs Zl Zp Cc Cf }} Co Cs Pd Ps Pe Pc Po Sm Sc Sk So Pi Pf", name))) return true;
            n.b = -2 - place("LC LD M N P S Z C }} L L1 all", name);
            return n.b < -1 || name.startsWith("java") && property(n, 1, place("LowerCase UpperCase TitleCase Digit Defined Letter LetterOrDigit JavaIdentifierStart JavaIdentifierPart UnicodeIdentifierStart UnicodeIdentifierPart IdentifierIgnorable ISOControl Mirrored Whitespace SpaceChar Alphabetic Ideographic", name.substring(4)));
        }

        boolean resolve(Node n, String name) {
            int eq = name.indexOf('=');
            if (eq >= 0) {
                String key = name.substring(0, eq).toLowerCase(), val = name.substring(eq + 1);
                if (key.equals("gc") || key.equals("general_category") ? plain(n, val)
                    : key.equals("sc") || key.equals("script") ? property(n, 4, RegexTables.scriptId(val))
                    : (key.equals("blk") || key.equals("block")) && property(n, 5, RegexTables.blockId(val))) return true;
                throw err("Unknown Unicode property {name=<" + key + ">, value=<" + val + ">}", pos - 1);
            }
            if (name.startsWith("In")) return property(n, 5, RegexTables.blockId(name.substring(2)));
            if (!name.startsWith("Is")) return plain(n, name);
            name = name.substring(2);
            String up = name.toUpperCase();
            int id = place("LOWER UPPER ASCII ALPHA DIGIT ALNUM PUNCT GRAPH PRINT BLANK CNTRL XDIGIT SPACE", up);
            if (id >= 0) {
                n.flags |= UNICODE_CHARACTER_CLASS;
                return property(n, 0, id);
            }
            id = place("IDEOGRAPHIC ALPHABETIC LETTER LOWERCASE UPPERCASE TITLECASE PUNCTUATION CONTROL WHITE_SPACE DIGIT HEX_DIGIT JOIN_CONTROL "
                + "NONCHARACTER_CODE_POINT ASSIGNED EMOJI EMOJI_PRESENTATION EMOJI_MODIFIER EMOJI_MODIFIER_BASE EMOJI_COMPONENT EXTENDED_PICTOGRAPHIC "
                + "WORD WHITESPACE HEXDIGIT JOINCONTROL NONCHARACTERCODEPOINT", up);
            return property(n, 2, id == 21 ? 8 : id > 21 ? id - 12 : id) || plain(n, name) || property(n, 4, RegexTables.scriptId(name));
        }

        // Sets how the characters of a class are read.
        Node classMode(Node n) {
            n.mode = (flags & CANON_EQ) != 0 && n.kind != KIND ? CLUSTER : small(n) ? UNIT : WHOLE;
            if (n.mode == WHOLE) pairs = true;
            return n;
        }

        // Whether the JDK reads the class char by char.
        static boolean small(Node n) {
            boolean uni = (n.flags & UNICODE_CHARACTER_CLASS) != 0;
            if (n.negated) return false;
            if (n.kind == KIND) return smallKind(n.a, uni);
            if (n.kind == PROP) return n.a == 0 && !uni;
            boolean fold = (n.flags & CASE_INSENSITIVE) != 0, all = fold && (n.flags & UNICODE_CASE) != 0;
            for (int i = 0; i < n.ranges.length; i += 2) {
                int lo = n.ranges[i], hi = n.ranges[i + 1];
                if (lo == -1) {
                    if (!smallKind(hi, uni)) return false;
                } else if (lo == hi ? wide(lo) || all && fold(lo) != Character.toUpperCase(lo) && (lo > 255 || outside(lo))
                    : fold || hi > 0xFFFF || lo <= 0xDFFF && hi >= 0xD800) return false;
            }
            for (int i = 0; n.classNodes != null && i < n.classNodes.length; i++) if (!small(n.classNodes[i])) return false;
            return n.alt == null || small(n.alt);
        }

        static boolean smallKind(int k, boolean uni) {
            return k == 'h' || k == 'v' || k >= 'a' && !uni;
        }

        // Letters below 256 that have another case above.
        static boolean outside(int c) {
            return "IiSsKk\u00b5\u00c5\u00e5\u00ff".indexOf(c) >= 0;
        }

        // What stands between brackets, up to the closing one. As `tail` it is what follows `&&`, and the bracket is left.
        Node parseClass(boolean tail) {
            enter();
            Node n = new Node(CLASS);
            n.flags = flags;
            int[] ranges = new int[8];
            int rn = 0;
            ArrayList<Node> subs = new ArrayList<>();
            // The last item if it was not a low character, and whether there was any such item.
            Node last = null;
            boolean more = false, again = false;
            int[] lows = new int[8];
            int lowN = 0;
            boolean first = !tail;
            if (first && at(pos) == '^') {
                n.negated = true;
                pos++;
            }
            while (true) {
                int c = peek();
                boolean plain = false;
                if (c == ']' && !first) break;
                if (c < 0) throw err("Unclosed character class", pos - 1);
                first = false;
                pos++;
                if (c == '&' && peek() != '&') {
                    // The JDK steps back one place only. With COMMENTS that may be a blank, and then the & is lost.
                    pos--;
                    c = read();
                    plain = true;
                } else if (c == '&') {
                    pos++;
                    Node all = null;
                    int d = peek();
                    while (d != ']' && d != '&') {
                        if (d == '[') pos++;
                        Node part = parseClass(d != '[');
                        if (all == null) {
                            all = new Node(CLASS);
                            all.flags = flags;
                            all.ranges = new int[0];
                            all.classNodes = new Node[] { part };
                        } else {
                            all.classNodes = Arrays.copyOf(all.classNodes, all.classNodes.length + 1);
                            all.classNodes[all.classNodes.length - 1] = part;
                        }
                        d = peek();
                    }
                    boolean none = rn == 0 && subs.size() == 0;
                    if (all == null) {
                        if (none) throw err("Bad class syntax", pos - 1);
                        if (last == null && more) throw err("Bad intersection syntax", pos - 1);
                    }
                    if (none) {
                        subs.add(all);
                    } else {
                        Node left = new Node(CLASS);
                        left.flags = flags;
                        left.ranges = Arrays.copyOf(ranges, rn);
                        left.classNodes = subs.toArray(new Node[0]);
                        // With nothing after it, && takes the last item once more. Only the JDK knows why.
                        left.alt = all != null ? all : last;
                        rn = 0;
                        subs.clear();
                        subs.add(left);
                        if (all == null) all = last == null ? left : last;
                    }
                    last = all;
                    more = again = true;
                    continue;
                }
                Node sub = null;
                int lo = c, e = c == '\\' ? at(pos) : 0;
                if (c == '[' && !plain) sub = parseClass(false);
                else if (e == 'd' || e == 'D' || e == 's' || e == 'S' || e == 'w' || e == 'W' || e == 'h' || e == 'H' || e == 'v' || e == 'V') {
                    pos++;
                    lo = -1;
                } else if (e == 'p' || e == 'P') {
                    pos++;
                    sub = parseProp(e == 'P');
                } else if (e != 0) lo = escaped();
                if (sub != null) {
                    subs.add(last = sub);
                    more = true;
                    continue;
                }
                int hi = lo < 0 ? e : lo;
                // Single characters below 256 are kept apart from the rest.
                boolean low = lo >= 0 && lo < 256 && !((flags & UNICODE_CASE) != 0 && (flags & CASE_INSENSITIVE) != 0 && outside(lo));
                if (lo >= 0 && peek() == '-') {
                    int d = at(pos + 1);
                    if (d < 0) throw err("Illegal character range", pos + 1);
                    if (d != ']' && d != '[') {
                        pos++;
                        low = false;
                        hi = read();
                        if (hi == '\\') {
                            hi = at(pos);
                            if (hi < 0) throw err("Illegal character range");
                            if (hi < 128 && "dDsSwWhHvV".indexOf(hi) >= 0) throw err("Illegal character range");
                            hi = escaped();
                        }
                        if (hi < lo) {
                            if (d != '\\') peek();
                            throw err("Illegal character range", pos - 1);
                        }
                    }
                }
                if (rn == ranges.length) ranges = Arrays.copyOf(ranges, rn * 2 + 2);
                ranges[rn++] = lo;
                ranges[rn++] = hi;
                last = null;
                if (low) {
                    // The JDK gathers these in one set, and each new one brings back those from before an &&.
                    if (lowN == lows.length) lows = Arrays.copyOf(lows, lowN * 2);
                    lows[lowN++] = lo;
                    lows[lowN++] = lo;
                    if (again) {
                        if (rn + lowN > ranges.length) ranges = Arrays.copyOf(ranges, rn + lowN + 8);
                        System.arraycopy(lows, 0, ranges, rn, lowN);
                        rn += lowN;
                        again = false;
                    }
                    continue;
                }
                last = new Node(CLASS);
                last.flags = flags;
                last.ranges = new int[] { lo, hi };
                more = true;
            }
            if (!tail) pos++;
            n.ranges = Arrays.copyOf(ranges, rn);
            if (subs.size() > 0) n.classNodes = subs.toArray(new Node[0]);
            depth--;
            return n;
        }

        int escaped() {
            if (pos >= len) throw err("Unclosed character class", pos);
            return escapeChar(p[pos++]);
        }
    }
}
