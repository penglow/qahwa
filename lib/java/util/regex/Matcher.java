package java.util.regex;

public final class Matcher implements MatchResult {
    private Pattern pattern;
    private CharSequence text;
    private int regionStart;
    private int regionEnd;
    private int appendPos;
    // Start and end of the last match. Every part that runs as a match of its own moves `last` too, and \b{g} and the next find() see that.
    private int first = -1;
    private int last;
    // Where \G is.
    private int oldLast = -1;
    // For each group its start, its end, and where it was entered.
    private int[] groups;
    private boolean hitEnd;
    private boolean requireEnd;
    private boolean anchoringBounds = true;
    private boolean transparentBounds;

    // Places in `groups` with their old values.
    private int[] undo = new int[48];
    private int undoLen;

    Matcher(Pattern pattern, CharSequence text) {
        this.pattern = pattern;
        this.text = text;
        this.regionEnd = text.length();
        allocGroups(pattern.groupCount);
    }

    private void allocGroups(int count) {
        groups = new int[count * 3 + 3];
        clearGroups();
    }

    private void clearGroups() {
        for (int i = 0; i < groups.length; i++) groups[i] = -1;
    }

    public Pattern pattern() {
        return pattern;
    }

    public Matcher usePattern(Pattern newPattern) {
        if (newPattern == null) Fail.nothing("Pattern cannot be null");
        this.pattern = newPattern;
        allocGroups(newPattern.groupCount);
        return this;
    }

    public Matcher reset() {
        regionStart = 0;
        regionEnd = text.length();
        appendPos = 0;
        first = oldLast = -1;
        last = 0;
        clearGroups();
        return this;
    }

    public Matcher reset(CharSequence input) {
        this.text = input;
        return reset();
    }

    public Matcher region(int start, int end) {
        int n = text.length();
        if (start < 0 || start > n) Fail.bounds("start");
        if (end < 0 || end > n) Fail.bounds("end");
        if (start > end) Fail.bounds("start > end");
        reset();
        regionStart = start;
        regionEnd = end;
        return this;
    }

    public int regionStart() {
        return regionStart;
    }

    public int regionEnd() {
        return regionEnd;
    }

    public Matcher useAnchoringBounds(boolean b) {
        anchoringBounds = b;
        return this;
    }

    public boolean hasAnchoringBounds() {
        return anchoringBounds;
    }

    public Matcher useTransparentBounds(boolean b) {
        transparentBounds = b;
        return this;
    }

    public boolean hasTransparentBounds() {
        return transparentBounds;
    }

    public boolean hitEnd() {
        return hitEnd;
    }

    public int groupCount() {
        return pattern.groupCount;
    }

    public Map<String, Integer> namedGroups() {
        return pattern.namedGroups();
    }

    public int start(String name) {
        return start(groupIndex(name));
    }

    public int end(String name) {
        return end(groupIndex(name));
    }

    public String group(String name) {
        return group(groupIndex(name));
    }

    int groupIndex(String name) {
        int g = pattern.groupIndexOf(name);
        if (g < 0) Fail.argument("No group with name <" + name + ">");
        return g;
    }

    public boolean hasMatch() {
        return first >= 0;
    }

    public boolean requireEnd() {
        return requireEnd;
    }

    public String toString() {
        String s = first >= 0 ? group() : null;
        return getClass().getName() + "[pattern=" + pattern.pattern() + " region=" + regionStart + "," + regionEnd + " lastmatch=" + (s == null ? "" : s) + "]";
    }

    private void requireMatch() {
        if (first < 0) Fail.state();
    }

    private int place(int group) {
        requireMatch();
        if (group < 0 || group > pattern.groupCount) Fail.bounds("No group " + group);
        return group * 3;
    }

    public int start() {
        requireMatch();
        return first;
    }

    public int start(int group) {
        return groups[place(group)];
    }

    public int end() {
        requireMatch();
        return last;
    }

    public int end(int group) {
        return groups[place(group) + 1];
    }

    public String group() {
        return group(0);
    }

    public String group(int group) {
        int i = place(group);
        return groups[i] < 0 ? null : text.subSequence(groups[i], groups[i + 1]).toString();
    }

    public MatchResult toMatchResult() {
        return new Snapshot(first, last, text.toString(), pattern, Arrays.copyOf(groups, groups.length));
    }

    private static final class Snapshot implements MatchResult {
        final int first, last;
        final String text;
        final Pattern pattern;
        final int[] groups;

        Snapshot(int first, int last, String text, Pattern pattern, int[] groups) {
            this.first = first;
            this.last = last;
            this.text = text;
            this.pattern = pattern;
            this.groups = groups;
        }

        private int place(int g) {
            if (first < 0) Fail.state();
            if (g < 0 || g > pattern.groupCount) Fail.bounds("No group " + g);
            return g * 3;
        }

        public int start() { place(0); return first; }
        public int start(int g) { return groups[place(g)]; }
        public int end() { place(0); return last; }
        public int end(int g) { return groups[place(g) + 1]; }
        public String group() { return group(0); }
        public String group(int g) { int i = place(g); return groups[i] < 0 ? null : text.substring(groups[i], groups[i + 1]); }
        public int groupCount() { return pattern.groupCount; }
        public Map<String, Integer> namedGroups() { return pattern.namedGroups(); }
        public boolean hasMatch() { return first >= 0; }
    }

    private void set(int i, int value) {
        if (undoLen == undo.length) undo = Arrays.copyOf(undo, undoLen * 2);
        undo[undoLen++] = i;
        undo[undoLen++] = groups[i];
        groups[i] = value;
    }

    private void rollback(int mark) {
        while (undoLen > mark) {
            undoLen -= 2;
            groups[undo[undoLen]] = undo[undoLen + 1];
        }
    }

    private int matchPos;
    // Where the match has to end, or -1.
    private int targetEnd;
    private int depth;

    private void begin(int from, int end) {
        clearGroups();
        undoLen = 0;
        if (failedN > 0) failed = null;
        failedN = 0;
        depth = 0;
        hitEnd = false;
        requireEnd = false;
        targetEnd = end;
        if (oldLast < 0) oldLast = from;
    }

    private boolean found(int from) {
        first = -1;
        if (matchNode(pattern.root, from, null)) {
            first = groups[0] = from;
            last = groups[1] = matchPos;
        }
        oldLast = last;
        return first >= 0;
    }

    public boolean matches() {
        begin(regionStart, regionEnd);
        return found(regionStart);
    }

    public boolean lookingAt() {
        begin(regionStart, -1);
        return found(regionStart);
    }

    public boolean find() {
        int next = last;
        if (next == first) next++;
        if (next < regionStart) next = regionStart;
        if (next > regionEnd) {
            clearGroups();
            return false;
        }
        return search(next);
    }

    public boolean find(int start) {
        int limit = text.length();
        if (start < 0 || start > limit) Fail.bounds("Illegal start index");
        reset();
        return search(start);
    }

    private boolean search(int from) {
        begin(from, -1);
        Pattern.Node root = pattern.root;
        if (root.kind == Pattern.ANCHOR && (root.a == 'A' || root.a == '^' && (root.flags & Pattern.MULTILINE) == 0)) {
            if (from == (anchoringBounds ? regionStart : 0)) return found(from);
            first = -1;
            oldLast = last;
            return false;
        }
        int limit = regionEnd - pattern.minLen, before = oldLast;
        for (int i = from; i <= limit; i++) {
            oldLast = before;
            if (found(i)) return true;
            rollback(0);
            if (pattern.pairs && i < limit && i + 1 < text.length() && Character.isHighSurrogate(text.charAt(i)) && Character.isLowSurrogate(text.charAt(i + 1))) i++;
        }
        first = -1;
        oldLast = last;
        hitEnd = true;
        return false;
    }

    // What is left to match after a part. With a count, it is another round of a loop.
    private static final class Cont {
        final Pattern.Node node;
        final Cont prev;
        final int count, from;

        Cont(Pattern.Node node, Cont prev, int count, int from) {
            this.node = node;
            this.prev = prev;
            this.count = count;
            this.from = from;
        }
    }

    private static Cont after(Pattern.Node n, Cont next) {
        return n.next == null ? next : new Cont(n.next, next, 0, 0);
    }

    private boolean go(Cont c, int pos) {
        if (c == null) {
            if (targetEnd >= 0 && pos != targetEnd) return false;
            matchPos = pos;
            return true;
        }
        return c.count > 0 ? loop(c.node, pos, c.prev, c.count, c.from) : matchNode(c.node, pos, c.prev);
    }

    // A part as a match of its own. What its groups took is not given back if something fails later.
    private boolean sub(Pattern.Node n, int pos) {
        int target = targetEnd, mark = undoLen;
        targetEnd = -1;
        boolean ok = matchNode(n, pos, null);
        targetEnd = target;
        if (ok) {
            undoLen = mark;
            last = matchPos;
        } else {
            rollback(mark);
        }
        return ok;
    }

    // The place after one character that fits, or -1.
    private int step(Pattern.Node n, int pos, boolean tight) {
        if (pos >= regionEnd) {
            hitEnd = true;
            return -1;
        }
        if (n.mode == Pattern.CLUSTER) return RegexText.stepClass(n, text, pos, regionEnd);
        char c = text.charAt(pos);
        if (n.mode == Pattern.UNIT || !Character.isHighSurrogate(c)) return Pattern.is(n, c) ? pos + 1 : -1;
        int cp = Pattern.cpAt(text, pos, text.length()), end = pos + Character.charCount(cp);
        if (end > regionEnd && (n.mode != Pattern.TEXT || Pattern.is(n, cp))) {
            hitEnd = true;
            if (!tight) return -1;
            cp = c;
            end = pos + 1;
        }
        return Pattern.is(n, cp) ? end : -1;
    }

    private boolean repeat(Pattern.Node q, int pos, Cont next) {
        Pattern.Node c = q.child;
        int min = q.min, max = q.max, mode = q.mode;
        boolean tight = q.form == Pattern.TIGHT, one = Pattern.single(c);
        int[] ends = mode != 0 || one && c.mode != Pattern.CLUSTER ? null : new int[8];
        int g = q.a * 3, start = groups[g], end = groups[g + 1];
        int n = 0, cur = pos, mark = undoLen;
        while (true) {
            if (n >= min && mode == 1) {
                if (go(next, cur)) return true;
                rollback(mark);
            }
            if (n == max) break;
            int to = -1;
            if (one) {
                to = step(c, cur, tight);
                if (to >= 0 && !tight) last = to;
            } else if (sub(c, cur)) {
                to = matchPos;
            }
            if (to < 0 || to == cur && n >= min && q.form != Pattern.MAYBE) break;
            if (ends != null) {
                if (n == ends.length) ends = Arrays.copyOf(ends, n * 2);
                ends[n] = to;
            }
            cur = to;
            n++;
        }
        if (mode == 2) return n >= min && go(next, cur);
        while (mode == 0 && n >= min) {
            if (g > 0) {
                groups[g] = n == 0 ? start : n == 1 ? pos : ends[n - 2];
                groups[g + 1] = n == 0 ? end : cur;
            }
            if (go(next, cur)) {
                // The JDK writes the group again here, over what a later round of a loop around this one took.
                if (g > 0 && n > min) {
                    groups[g] = n == 1 ? pos : ends[n - 2];
                    groups[g + 1] = cur;
                }
                return true;
            }
            rollback(mark);
            if (n == min) break;
            n--;
            if (ends != null) cur = n == 0 ? pos : ends[n - 1];
            else if (--cur > pos && Character.isLowSurrogate(text.charAt(cur)) && Character.isHighSurrogate(text.charAt(cur - 1))) cur--;
        }
        if (g > 0) {
            groups[g] = start;
            groups[g + 1] = end;
        }
        return false;
    }

    private void deeper() {
        if (++depth > 8000) throw new StackOverflowError();
    }

    // Where the loops of pattern.memos have tried another round for nothing: a hash set of numbers above 0. It keeps `(a|aa)+b` from
    // taking for ever. The JDK has it too, and with \b{g} it can be seen.
    private int[] failed;
    private int failedN;

    // The place of `key` in the set, or of the gap where it belongs.
    private int slot(int key) {
        int i = key * 0x9E3779B1 >>> 8 & failed.length - 1;
        while (failed[i] != 0 && failed[i] != key) i = i + 1 & failed.length - 1;
        return i;
    }

    private void remember(int key) {
        if (failed == null) failed = new int[32];
        if (failedN * 2 >= failed.length) {
            int[] old = failed;
            failed = new int[old.length * 2];
            for (int i = 0; i < old.length; i++) if (old[i] != 0) failed[slot(old[i])] = old[i];
        }
        int i = slot(key);
        if (failed[i] == 0) failedN++;
        failed[i] = key;
    }

    // `count` rounds are done, the last one began at `from`.
    private boolean loop(Pattern.Node q, int pos, Cont next, int count, int from) {
        deeper();
        int mark = undoLen, key = q.b > 0 && pattern.memos > 0 && count > 0 && count >= q.min ? pos * pattern.memos + q.b : 0;
        boolean ok = false, more = (q.max < 0 || count < q.max) && !(key > 0 && failed != null && failed[slot(key)] == key);
        if (count > 0 && from == pos) {
            ok = go(next, pos);
        } else {
            if (q.mode == 1 && count >= q.min) {
                ok = go(next, pos);
                if (!ok) rollback(mark);
            }
            if (!ok && more) {
                ok = matchNode(q.child, pos, new Cont(q, next, count + 1, pos));
                if (!ok) {
                    rollback(mark);
                    if (key > 0) remember(key);
                }
            }
            if (!ok && q.mode == 0 && count >= q.min) ok = go(next, pos);
        }
        depth--;
        return ok;
    }

    private boolean behind(Pattern.Node n, int pos) {
        boolean pairs = n.mode == 1;
        int from = pos - n.max, at = pos - n.min, mark = undoLen, target = targetEnd;
        if (pairs) {
            from = back(pos, n.max);
            if (n.max < 0) {
                // A longest length that ran over counts forwards here, or not at all.
                from = pos;
                for (int i = n.max; i < 0 && i > Integer.MIN_VALUE && from < text.length(); i++) from += Character.charCount(Pattern.cpAt(text, from, text.length()));
                from = pos * 2 - from;
            }
            at = back(pos, n.min);
        }
        if (from < regionStart) from = regionStart;
        targetEnd = pos;
        boolean ok = false;
        while (!ok && at >= from) {
            ok = matchNode(n.child, at, null);
            if (!ok) rollback(mark);
            at = pairs && at > from ? back(at, 1) : at - 1;
        }
        targetEnd = target;
        if (ok) undoLen = mark;
        return ok;
    }

    // `n` whole characters before `pos`, or the start of the text.
    private int back(int pos, int n) {
        while (n > 0 && --pos >= 0) {
            if (pos > 0 && Character.isLowSurrogate(text.charAt(pos)) && Character.isHighSurrogate(text.charAt(pos - 1))) pos--;
            n--;
        }
        return pos < 0 ? 0 : pos;
    }

    private boolean matchNode(Pattern.Node n, int pos, Cont next) {
        deeper();
        boolean ok = walk(n, pos, next);
        depth--;
        return ok;
    }

    private boolean walk(Pattern.Node n, int pos, Cont next) {
        for (; n != null; n = n.next) {
            switch (n.kind) {
                case Pattern.LIT: case Pattern.ANY: case Pattern.KIND: case Pattern.CLASS: case Pattern.PROP:
                    pos = step(n, pos, false);
                    if (pos < 0) return false;
                    break;
                case Pattern.GRAPHEME:
                    if (pos >= regionEnd) {
                        hitEnd = true;
                        return false;
                    }
                    pos = RegexText.clusterEnd(text, pos, regionEnd);
                    break;
                case Pattern.GB: {
                    int low = transparentBounds ? 0 : regionStart, high = transparentBounds ? text.length() : regionEnd;
                    if (pos == low) break;
                    if (pos >= high) {
                        hitEnd = true;
                        requireEnd = true;
                    } else if (Character.isLowSurrogate(text.charAt(pos)) && Character.isHighSurrogate(text.charAt(pos - 1))) {
                        return false;
                    } else {
                        if (last > high) Fail.bounds("Range [" + last + ", " + high + ") out of bounds for length " + text.length());
                        text.charAt(last);
                        if (pos < RegexText.clusterEnd(text, last, high)) return false;
                    }
                    break;
                }
                case Pattern.LINEBREAK: {
                    if (pos >= regionEnd) {
                        hitEnd = true;
                        return false;
                    }
                    char c = text.charAt(pos++);
                    if (!Pattern.isKind('v', c, 0)) return false;
                    if (c != '\r') break;
                    if (pos >= regionEnd) hitEnd = true;
                    else if (text.charAt(pos) == '\n') {
                        int mark = undoLen;
                        Cont after = after(n, next);
                        if (go(after, pos + 1)) return true;
                        rollback(mark);
                        return go(after, pos);
                    }
                    break;
                }
                case Pattern.GROUP_START:
                    set(n.a * 3 + 2, pos);
                    break;
                case Pattern.GROUP_END:
                    set(n.a * 3, groups[n.a * 3 + 2]);
                    set(n.a * 3 + 1, pos);
                    break;
                case Pattern.BACKREF: {
                    int g = n.a * 3;
                    if (n.a > pattern.groupCount || groups[g + 1] < 0) return false;
                    int from = groups[g], to = groups[g + 1];
                    if (pos + to - from > regionEnd) {
                        hitEnd = true;
                        return false;
                    }
                    boolean fold = (n.flags & Pattern.CASE_INSENSITIVE) != 0;
                    while (from < to) {
                        int a = fold ? Pattern.cpAt(text, from, text.length()) : text.charAt(from), b = fold ? Pattern.cpAt(text, pos, text.length()) : text.charAt(pos);
                        if (!Pattern.sameChar(a, b, n.flags)) return false;
                        from += Character.charCount(a);
                        pos += Character.charCount(b);
                    }
                    break;
                }
                case Pattern.ANCHOR:
                    if (!checkAnchor(n.a, pos, n.flags)) return false;
                    break;
                case Pattern.BRANCH: {
                    Cont after = after(n, next);
                    int mark = undoLen;
                    if (matchNode(n.child, pos, after)) return true;
                    rollback(mark);
                    return matchNode(n.alt, pos, after);
                }
                case Pattern.QUANT:
                    next = after(n, next);
                    return n.form == Pattern.LOOP ? loop(n, pos, next, 0, 0) : repeat(n, pos, next);
                case Pattern.ATOMIC:
                    if (!sub(n.child, pos)) return false;
                    pos = matchPos;
                    break;
                case Pattern.LOOK: {
                    int from = regionStart, to = regionEnd;
                    boolean ok;
                    if (n.a < 2) {
                        if (transparentBounds) regionEnd = text.length();
                        if (n.a == 1 && pos >= regionEnd) requireEnd = true;
                        ok = sub(n.child, pos);
                    } else {
                        if (transparentBounds) regionStart = 0;
                        ok = behind(n, pos);
                    }
                    regionStart = from;
                    regionEnd = to;
                    if (ok == ((n.a & 1) != 0)) return false;
                    break;
                }
                default:
                    break;
            }
        }
        return go(next, pos);
    }

    // Whether a word character stands before or after `pos`. A mark is one if a letter or digit carries it.
    private boolean isWord(int pos, int flags, boolean before) {
        int low = transparentBounds ? 0 : regionStart, high = transparentBounds ? text.length() : regionEnd;
        int c = before ? charBefore(pos, low) : pos < high ? Pattern.cpAt(text, pos, text.length()) : -1;
        if (c < 0 || Pattern.isKind('w', c, flags)) return c >= 0;
        if (c < 128 || RegexTables.category(c) != 6) return false;
        if (before) pos -= Character.charCount(c);
        // The JDK goes back by chars here, so a letter of two chars does not count.
        while (--pos >= low) {
            c = text.charAt(pos);
            if (RegexTables.category(c) != 6) return Character.isLetterOrDigit(c);
        }
        return false;
    }

    private int charBefore(int pos, int low) {
        if (pos <= low) return -1;
        return Pattern.cpAt(text, back(pos, 1), pos);
    }

    private boolean checkAnchor(int kind, int pos, int flags) {
        int high = transparentBounds ? text.length() : regionEnd;
        int startBound = anchoringBounds ? regionStart : 0;
        int endBound = anchoringBounds ? regionEnd : text.length();
        boolean multi = (flags & Pattern.MULTILINE) != 0;
        switch (kind) {
            case 'A': return pos == startBound;
            case 'z':
                if (pos == endBound) {
                    hitEnd = true;
                    return true;
                }
                return false;
            case 'Z':
                if (pos >= endBound) {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if (pos >= endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) {
                    if ((flags & Pattern.UNIX_LINES) == 0 && text.charAt(pos) == '\n' && pos > 0 && text.charAt(pos - 1) == '\r') return false;
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if ((flags & Pattern.UNIX_LINES) == 0 && pos >= endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                return false;
            case '^':
                if (multi && pos >= endBound) {
                    hitEnd = true;
                    return false;
                }
                if (pos == startBound) return true;
                if (!multi || pos < startBound) return false;
                char prev = text.charAt(pos - 1);
                return Pattern.isLineTerm(prev, flags) && !(prev == '\r' && text.charAt(pos) == '\n');
            case '$':
                if (pos >= endBound) {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if (multi) {
                    char c = text.charAt(pos);
                    if (c == '\n' && pos > 0 && text.charAt(pos - 1) == '\r' && (flags & Pattern.UNIX_LINES) == 0) return false;
                    return Pattern.isLineTerm(c, flags);
                }
                if (pos >= endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) {
                    if ((flags & Pattern.UNIX_LINES) == 0 && text.charAt(pos) == '\n' && pos > 0 && text.charAt(pos - 1) == '\r') return false;
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if ((flags & Pattern.UNIX_LINES) == 0 && pos >= endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                return false;
            case 'b': {
                if (pos >= high) {
                    hitEnd = true;
                    requireEnd = true;
                }
                return isWord(pos, flags, true) != isWord(pos, flags, false);
            }
            case 'B': {
                if (pos >= high) {
                    hitEnd = true;
                    requireEnd = true;
                }
                return isWord(pos, flags, true) == isWord(pos, flags, false);
            }
            case 'G': return pos == oldLast;
            default: return false;
        }
    }

    public static String quoteReplacement(String s) {
        if (s.indexOf('\\') < 0 && s.indexOf('$') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length() + 4);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' || c == '$') sb.append('\\');
            sb.append(c);
        }
        return sb.toString();
    }

    public Matcher appendReplacement(StringBuffer sb, String replacement) {
        StringBuilder b = new StringBuilder();
        b.append(sb);
        appendReplacement(b, replacement);
        sb.setLength(0);
        sb.append(b);
        return this;
    }

    public StringBuffer appendTail(StringBuffer sb) {
        sb.append(text, appendPos, text.length());
        return sb;
    }

    public Matcher appendReplacement(StringBuilder sb, String replacement) {
        requireMatch();
        if (replacement == null) Fail.nothing("replacement");
        sb.append(text, appendPos, first);
        int n = replacement.length();
        for (int i = 0; i < n; i++) {
            char c = replacement.charAt(i);
            if (c == '\\') {
                if (++i == n) Fail.argument("character to be escaped is missing");
                sb.append(replacement.charAt(i));
            } else if (c == '$') {
                if (++i == n) Fail.argument("Illegal group reference: group index is missing");
                c = replacement.charAt(i);
                if (c == '{') {
                    int end = replacement.indexOf('}', i + 1);
                    if (end < 0) Fail.argument("named capturing group is missing trailing '}'");
                    String name = replacement.substring(i + 1, end);
                    if (name.length() == 0) Fail.argument("named capturing group has 0 length name");
                    char nf = name.charAt(0);
                    if (nf >= '0' && nf <= '9') Fail.argument("capturing group name {" + name + "} starts with digit character");
                    int idx = pattern.groupIndexOf(name);
                    if (idx < 0) Fail.argument("No group with name {" + name + "}");
                    String g = group(idx);
                    if (g != null) sb.append(g);
                    i = end;
                } else if (c >= '0' && c <= '9') {
                    int ref = c - '0';
                    while (i + 1 < n) {
                        char d = replacement.charAt(i + 1);
                        if (d < '0' || d > '9') break;
                        int next = ref * 10 + (d - '0');
                        if (next > pattern.groupCount) break;
                        ref = next;
                        i++;
                    }
                    if (ref > pattern.groupCount) Fail.bounds("No group " + ref);
                    String g = group(ref);
                    if (g != null) sb.append(g);
                } else {
                    Fail.argument("Illegal group reference");
                }
            } else {
                sb.append(c);
            }
        }
        appendPos = last;
        return this;
    }

    public StringBuilder appendTail(StringBuilder sb) {
        sb.append(text, appendPos, text.length());
        return sb;
    }

    public String replaceAll(String replacement) {
        reset();
        boolean result = find();
        if (!result) return text.toString();
        StringBuilder sb = new StringBuilder();
        do {
            appendReplacement(sb, replacement);
            result = find();
        } while (result);
        appendTail(sb);
        return sb.toString();
    }

    public String replaceAll(Function<MatchResult, String> replacer) {
        if (replacer == null) Fail.nothing("replacer");
        reset();
        boolean result = find();
        if (!result) return text.toString();
        StringBuilder sb = new StringBuilder();
        do {
            appendReplacement(sb, quoteReplacement(replacer.apply(toMatchResult())));
            result = find();
        } while (result);
        appendTail(sb);
        return sb.toString();
    }

    public String replaceFirst(String replacement) {
        if (replacement == null) Fail.nothing("replacement");
        reset();
        if (!find()) return text.toString();
        StringBuilder sb = new StringBuilder();
        appendReplacement(sb, replacement);
        appendTail(sb);
        return sb.toString();
    }

    public String replaceFirst(Function<MatchResult, String> replacer) {
        if (replacer == null) Fail.nothing("replacer");
        reset();
        if (!find()) return text.toString();
        StringBuilder sb = new StringBuilder();
        appendReplacement(sb, quoteReplacement(replacer.apply(toMatchResult())));
        appendTail(sb);
        return sb.toString();
    }

    private static final class ResultsIterator implements Iterator<MatchResult> {
        final Matcher m;
        MatchResult next;
        boolean done;

        ResultsIterator(Matcher m) {
            this.m = m;
        }

        private void advance() {
            if (!done && next == null) {
                if (m.find()) next = m.toMatchResult();
                else done = true;
            }
        }

        public boolean hasNext() {
            advance();
            return next != null;
        }

        public MatchResult next() {
            advance();
            if (next == null) Fail.element();
            MatchResult r = next;
            next = null;
            return r;
        }
    }

    public Stream<MatchResult> results() {
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(new ResultsIterator(this), Spliterator.ORDERED | Spliterator.NONNULL), false);
    }
}
