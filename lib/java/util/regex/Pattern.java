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
        ATOMIC = 12, SEQ = 13, LINEBREAK = 14;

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
    final Map<String, Integer> namedGroups;

    private Pattern(String regex, int flags) {
        if (regex == null) Fail.nothing("regex");
        this.regex = regex;
        this.flags = flags;
        Compiler c = new Compiler(regex, flags);
        this.root = c.compile();
        this.groupCount = c.groups;
        this.namedGroups = c.names == null ? Collections.emptyMap() : Collections.unmodifiableMap(c.names);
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
        return namedGroups;
    }

    public String[] split(CharSequence input) {
        return split(input, 0);
    }

    public String[] split(CharSequence input, int limit) {
        int index = 0;
        boolean matchLimited = limit > 0;
        ArrayList<String> list = new ArrayList<>();
        Matcher m = matcher(input);
        while (m.find()) {
            if (!matchLimited || list.size() < limit - 1) {
                if (index == 0 && index == m.start() && m.start() == m.end()) {
                    continue;
                }
                list.add(input.subSequence(index, m.start()).toString());
                index = m.end();
            } else if (list.size() == limit - 1) {
                list.add(input.subSequence(index, input.length()).toString());
                index = m.end();
                break;
            }
        }
        if (index == 0) return new String[] { input.toString() };
        if (!matchLimited || list.size() < limit) {
            list.add(input.subSequence(index, input.length()).toString());
        }
        int resultSize = list.size();
        if (limit == 0) {
            while (resultSize > 0 && list.get(resultSize - 1).length() == 0) resultSize--;
        }
        String[] res = new String[resultSize];
        for (int i = 0; i < resultSize; i++) res[i] = list.get(i);
        return res;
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
                if (inClass(sub, c, flags)) {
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

    static int minLen(Node n) {
        int sum = 0;
        for (; n != null && n.kind != DONE; n = n.next) {
            switch (n.kind) {
                case LIT: case ANY: case KIND: case CLASS: case BACKREF: case LINEBREAK:
                    if (n.kind == BACKREF) return 0;
                    sum += n.kind == LIT && n.a > 0xFFFF ? 2 : 1;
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

    static int maxLen(Node n) {
        int sum = 0;
        for (; n != null && n.kind != DONE; n = n.next) {
            int cur;
            switch (n.kind) {
                case LIT: cur = n.a > 0xFFFF ? 2 : 1; break;
                case ANY: case KIND: case CLASS: cur = 2; break;
                case LINEBREAK: cur = 2; break;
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

    private static final class Compiler {
        final String s;
        final int len;
        int pos;
        int flags;
        int groups;
        HashMap<String, Integer> names;

        Compiler(String s, int flags) {
            this.s = s;
            this.len = s.length();
            this.flags = flags;
        }

        PatternSyntaxException err(String msg) {
            return new PatternSyntaxException(msg, s, pos);
        }

        PatternSyntaxException err(String msg, int at) {
            return new PatternSyntaxException(msg, s, at);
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
                    return qn;
                }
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
            if (pos >= len || s.charAt(pos) != '}') return null;
            pos++;
            if (max >= 0 && max < min) throw err("Illegal repetition range");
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
            if (c == '\\') return parseEscape(startPos);
            return lit(c);
        }

        Node parseGroup() {
            int savedFlags = flags;
            if (pos < len && s.charAt(pos) == '?') {
                pos++;
                if (pos >= len) throw err("Unclosed group");
                char c = s.charAt(pos);
                if (c == ':') {
                    pos++;
                    Node body = parseAlt();
                    expect(')');
                    return body == null ? new Node(SEQ) : body;
                }
                if (c == '>') {
                    pos++;
                    Node n = new Node(ATOMIC);
                    n.child = parseAlt();
                    expect(')');
                    return n;
                }
                if (c == '=' || c == '!') {
                    pos++;
                    Node n = new Node(LOOK);
                    n.a = c == '=' ? 0 : 1;
                    n.child = parseAlt();
                    expect(')');
                    return n;
                }
                if (c == '<') {
                    pos++;
                    if (pos >= len) throw err("Unclosed group");
                    char d = s.charAt(pos);
                    if (d == '=' || d == '!') {
                        pos++;
                        Node n = new Node(LOOK);
                        n.a = d == '=' ? 2 : 3;
                        n.child = parseAlt();
                        expect(')');
                        return n;
                    }
                    String name = readGroupName();
                    int g = ++groups;
                    if (names == null) names = new HashMap<>();
                    if (names.containsKey(name)) throw err("Named capturing group <" + name + "> is already defined", pos - 1);
                    names.put(name, Integer.valueOf(g));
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
                if (pos < len && s.charAt(pos) == ':') {
                    pos++;
                    flags = f;
                    Node body = parseAlt();
                    expect(')');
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
            Node body = parseAlt();
            expect(')');
            Node en = new Node(GROUP_END);
            en.a = g;
            st.next = body == null ? en : append(body, en);
            return st;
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
            if (pos >= len) throw err("Named capturing group is missing trailing '>'");
            String name = s.substring(start, pos);
            pos++;
            if (name.length() == 0) throw err("Capturing group name cannot be empty", start);
            char f = name.charAt(0);
            if (!((f >= 'a' && f <= 'z') || (f >= 'A' && f <= 'Z'))) {
                throw err("named capturing group is missing trailing '>'", start);
            }
            for (int i = 1; i < name.length(); i++) {
                char ch = name.charAt(i);
                if (!((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9'))) {
                    throw err("Illegal character in group name", start + i);
                }
            }
            return name;
        }

        Node parseEscape(int startPos) {
            if (pos >= len) throw err("Unexpected internal error", startPos);
            int c = nextChar();
            switch (c) {
                case 'b': case 'B': case 'A': case 'z': case 'Z': case 'G': {
                    Node n = new Node(ANCHOR);
                    n.a = c;
                    n.flags = flags;
                    return n;
                }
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
                    Integer idx = names == null ? null : names.get(name);
                    if (idx == null) throw err("Named capturing group <" + name + "> does not exist", pos - 1);
                    Node n = new Node(BACKREF);
                    n.a = idx.intValue();
                    n.flags = flags;
                    return n;
                }
                case 'Q': {
                    Node head = null, tail = null;
                    while (pos < len) {
                        if (s.charAt(pos) == '\\' && pos + 1 < len && s.charAt(pos + 1) == 'E') {
                            pos += 2;
                            break;
                        }
                        Node ch = lit(nextChar());
                        if (head == null) head = tail = ch;
                        else { tail.next = ch; tail = ch; }
                    }
                    return head == null ? new Node(SEQ) : head;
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
                    return lit(escapeChar(c));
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
                        pos++;
                        int v = 0, count = 0;
                        while (pos < len && s.charAt(pos) != '}') {
                            int d = Character.digit(s.charAt(pos++), 16);
                            if (d < 0) throw err("Illegal hexadecimal escape sequence");
                            v = (v << 4) | d;
                            count++;
                        }
                        if (count == 0 || pos >= len) throw err("Illegal hexadecimal escape sequence");
                        pos++;
                        return v;
                    }
                    return readHex(2);
                }
                case 'u':
                    return readHex(4);
                case 'c':
                    if (pos >= len) throw err("Illegal control escape sequence");
                    return s.charAt(pos++) ^ 64;
                default:
                    if (c < 128 && Character.isLetterOrDigit(c)) {
                        throw err("Illegal/unsupported escape sequence");
                    }
                    return c;
            }
        }

        int readHex(int n) {
            int v = 0;
            for (int i = 0; i < n; i++) {
                if (pos >= len) throw err("Illegal hexadecimal escape sequence");
                int d = Character.digit(s.charAt(pos++), 16);
                if (d < 0) throw err("Illegal hexadecimal escape sequence");
                v = (v << 4) | d;
            }
            return v;
        }

        Node parseClass() {
            Node n = new Node(CLASS);
            n.flags = flags;
            if (pos < len && s.charAt(pos) == '^') {
                n.negated = true;
                pos++;
            }
            int[] ranges = new int[16];
            int rn = 0;
            ArrayList<Node> subs = null;
            Node interTail = null;
            boolean first = true;
            while (pos < len) {
                char ch = s.charAt(pos);
                if (!first && ch == ']') {
                    pos++;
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
                if (ch == '&' && pos + 1 < len && s.charAt(pos + 1) == '&') {
                    pos += 2;
                    Node rhs = parseClassTail();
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
                    lo = escapeChar(e);
                }
                int hi = lo;
                if (pos + 1 < len && s.charAt(pos) == '-' && s.charAt(pos + 1) != ']') {
                    pos++; // '-'
                    hi = nextChar();
                    if (hi == '\\') hi = escapeChar(nextChar());
                    if (hi < lo) throw err("Illegal character range", pos - 1);
                }
                ranges = grow(ranges, rn + 2);
                ranges[rn++] = lo;
                ranges[rn++] = hi;
            }
            throw err("Unclosed character class", pos - 1);
        }

        Node parseClassTail() {
            Node n = new Node(CLASS);
            n.flags = flags;
            int[] ranges = new int[8];
            int rn = 0;
            ArrayList<Node> subs = null;
            while (pos < len) {
                char ch = s.charAt(pos);
                if (ch == ']' || (ch == '&' && pos + 1 < len && s.charAt(pos + 1) == '&')) {
                    int[] r = new int[rn];
                    System.arraycopy(ranges, 0, r, 0, rn);
                    n.ranges = r;
                    if (subs != null) n.classNodes = subs.toArray(new Node[0]);
                    return n;
                }
                if (ch == '[') {
                    pos++;
                    if (subs == null) subs = new ArrayList<>();
                    subs.add(parseClass());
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
                    lo = escapeChar(e);
                }
                int hi = lo;
                if (pos + 1 < len && s.charAt(pos) == '-' && s.charAt(pos + 1) != ']') {
                    pos++;
                    hi = nextChar();
                    if (hi == '\\') hi = escapeChar(nextChar());
                    if (hi < lo) throw err("Illegal character range", pos - 1);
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
