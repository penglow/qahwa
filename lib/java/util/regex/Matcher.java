package java.util.regex;

public final class Matcher implements MatchResult {
    private Pattern pattern;
    private CharSequence text;
    private int regionStart;
    private int regionEnd;
    private int appendPos;
    private int lastEnd = -1;
    private int[] gStart;
    private int[] gEnd;
    private boolean matched;
    private boolean hitEnd;
    private boolean requireEnd;
    private boolean anchoringBounds = true;
    private boolean transparentBounds;

    private int[] undo = new int[48];
    private int undoLen;

    Matcher(Pattern pattern, CharSequence text) {
        this.pattern = pattern;
        this.text = text;
        this.regionEnd = text.length();
        allocGroups(pattern.groupCount);
    }

    private void allocGroups(int count) {
        gStart = new int[count + 1];
        gEnd = new int[count + 1];
        clearGroups();
    }

    private void clearGroups() {
        for (int i = 0; i < gStart.length; i++) {
            gStart[i] = -1;
            gEnd[i] = -1;
        }
    }

    public Pattern pattern() {
        return pattern;
    }

    public Matcher usePattern(Pattern newPattern) {
        if (newPattern == null) Fail.nothing("Pattern cannot be null");
        this.pattern = newPattern;
        allocGroups(newPattern.groupCount);
        matched = false;
        return this;
    }

    public Matcher reset() {
        regionStart = 0;
        regionEnd = text.length();
        appendPos = 0;
        lastEnd = -1;
        matched = false;
        hitEnd = false;
        requireEnd = false;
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
        Integer g = pattern.namedGroups().get(name);
        if (g == null) Fail.argument("No group with name <" + name + ">");
        return g.intValue();
    }

    public boolean hasMatch() {
        return matched;
    }

    public boolean requireEnd() {
        return requireEnd;
    }

    public String toString() {
        String last = matched ? group() : "null";
        return getClass().getName() + "[pattern=" + pattern.pattern() + " region=" + regionStart + "," + regionEnd + " lastmatch=" + last + "]";
    }

    private void requireMatch() {
        if (!matched) Fail.state();
    }

    public int start() {
        return start(0);
    }

    public int start(int group) {
        requireMatch();
        if (group < 0 || group > pattern.groupCount) Fail.bounds("No group " + group);
        return gStart[group];
    }

    public int end() {
        return end(0);
    }

    public int end(int group) {
        requireMatch();
        if (group < 0 || group > pattern.groupCount) Fail.bounds("No group " + group);
        return gEnd[group];
    }

    public String group() {
        return group(0);
    }

    public String group(int group) {
        requireMatch();
        if (group < 0 || group > pattern.groupCount) Fail.bounds("No group " + group);
        if (gStart[group] < 0) return null;
        return text.subSequence(gStart[group], gEnd[group]).toString();
    }

    public MatchResult toMatchResult() {
        return new Snapshot(text, pattern.groupCount, pattern.namedGroups(), gStart, gEnd, matched);
    }

    private static final class Snapshot implements MatchResult {
        final CharSequence text;
        final int groupCount;
        final Map<String, Integer> names;
        final int[] gStart, gEnd;
        final boolean matched;

        Snapshot(CharSequence text, int groupCount, Map<String, Integer> names, int[] gs, int[] ge, boolean matched) {
            this.text = text.toString();
            this.groupCount = groupCount;
            this.names = names;
            this.gStart = new int[gs.length];
            this.gEnd = new int[ge.length];
            System.arraycopy(gs, 0, this.gStart, 0, gs.length);
            System.arraycopy(ge, 0, this.gEnd, 0, ge.length);
            this.matched = matched;
        }

        private void check(int g) {
            if (!matched) Fail.state();
            if (g < 0 || g > groupCount) Fail.bounds("No group " + g);
        }

        public int start() { return start(0); }
        public int start(int g) { check(g); return gStart[g]; }
        public int end() { return end(0); }
        public int end(int g) { check(g); return gEnd[g]; }
        public String group() { return group(0); }
        public String group(int g) { check(g); return gStart[g] < 0 ? null : text.subSequence(gStart[g], gEnd[g]).toString(); }
        public int groupCount() { return groupCount; }
        public Map<String, Integer> namedGroups() { return names; }
        public boolean hasMatch() { return matched; }
    }

    private void save(int g) {
        if (undoLen + 3 > undo.length) {
            int[] a = new int[undo.length * 2];
            System.arraycopy(undo, 0, a, 0, undoLen);
            undo = a;
        }
        undo[undoLen++] = g;
        undo[undoLen++] = gStart[g];
        undo[undoLen++] = gEnd[g];
    }

    private void rollback(int mark) {
        while (undoLen > mark) {
            int e = undo[--undoLen];
            int s = undo[--undoLen];
            int g = undo[--undoLen];
            gStart[g] = s;
            gEnd[g] = e;
        }
    }

    private int matchPos = -1;
    private int targetEnd = -1;
    private int depth;

    private boolean runFrom(int pos, int mustEnd) {
        clearGroups();
        undoLen = 0;
        hitEnd = false;
        requireEnd = false;
        targetEnd = mustEnd;
        depth = 0;
        if (matchNode(pattern.root, pos, null, 0)) {
            gStart[0] = pos;
            gEnd[0] = matchPos;
            lastEnd = matchPos;
            matched = true;
            if (matchPos == regionEnd && hitEnd) requireEnd = true;
            return true;
        }
        matched = false;
        return false;
    }

    public boolean matches() {
        return runFrom(regionStart, regionEnd);
    }

    public boolean lookingAt() {
        return runFrom(regionStart, -1);
    }

    public boolean find() {
        int next = matched ? lastEnd : regionStart;
        if (matched && gStart[0] == gEnd[0]) next++;
        if (next > regionEnd) {
            matched = false;
            return false;
        }
        return findFrom(next);
    }

    public boolean find(int start) {
        int limit = text.length();
        if (start < 0 || start > limit) Fail.bounds("Illegal start index");
        reset();
        return findFrom(start);
    }

    private boolean findFrom(int start) {
        for (int i = start; i <= regionEnd; i++) {
            if (runFrom(i, -1)) return true;
            if (i < regionEnd && Character.isHighSurrogate(text.charAt(i)) && i + 1 < regionEnd && Character.isLowSurrogate(text.charAt(i + 1))) {
                i++;
            }
        }
        hitEnd = true;
        return false;
    }

    private static final class Cont {
        final Pattern.Node node;
        final Cont prev;
        final int min, max, count, lastPos;

        Cont(Pattern.Node node, Cont prev) {
            this(node, prev, 0, 0, 0, -1);
        }

        Cont(Pattern.Node node, Cont prev, int min, int max, int count, int lastPos) {
            this.node = node;
            this.prev = prev;
            this.min = min;
            this.max = max;
            this.count = count;
            this.lastPos = lastPos;
        }
    }

    private boolean callCont(Cont c, int pos) {
        if (c == null) {
            if (targetEnd >= 0 && pos != targetEnd) return false;
            matchPos = pos;
            return true;
        }
        if (c.node.kind == Pattern.QUANT) {
            return stepQuant(c.node, pos, c.prev, c.count, c.lastPos);
        }
        return matchNode(c.node, pos, c.prev, 0);
    }

    private boolean stepQuant(Pattern.Node q, int pos, Cont next, int count, int lastPos) {
        if (++depth > 8000) {
            depth--;
            throw new StackOverflowError();
        }
        try {
            if (count >= q.min && lastPos == pos) return callCont(next, pos);
            int[] ends = new int[8];
            int[] marks = new int[8];
            int n = 0;
            int cur = pos;
            int startMark = undoLen;
            int savedTarget = targetEnd;
            targetEnd = -1;
            while (q.max < 0 || n < q.max) {
                int mark = undoLen;
                int prev = cur;
                if (!matchNode(q.child, cur, null, 0)) {
                    rollback(mark);
                    break;
                }
                cur = matchPos;
                if (n == ends.length) {
                    int[] a = new int[n * 2], b = new int[n * 2];
                    System.arraycopy(ends, 0, a, 0, n);
                    System.arraycopy(marks, 0, b, 0, n);
                    ends = a;
                    marks = b;
                }
                ends[n] = cur;
                marks[n] = undoLen;
                n++;
                if (cur == prev && n >= q.min) break;
            }
            targetEnd = savedTarget;
            if (n < q.min) {
                rollback(startMark);
                return false;
            }
            if (q.mode == 2) return callCont(next, cur);
            if (q.mode == 1) {
                for (int i = q.min; i <= n; i++) {
                    rollback(i == 0 ? startMark : marks[i - 1]);
                    int at = i == 0 ? pos : ends[i - 1];
                    if (callCont(next, at)) return true;
                }
                rollback(startMark);
                return false;
            }
            for (int i = n; i >= q.min; i--) {
                rollback(i == 0 ? startMark : marks[i - 1]);
                int at = i == 0 ? pos : ends[i - 1];
                if (callCont(next, at)) return true;
            }
            rollback(startMark);
            return false;
        } finally {
            depth--;
        }
    }

    private boolean matchNode(Pattern.Node n, int pos, Cont next, int unused) {
        if (++depth > 8000) {
            depth--;
            throw new StackOverflowError();
        }
        try {
            int low = transparentBounds ? 0 : regionStart;
            int high = transparentBounds ? text.length() : regionEnd;
            while (n != null) {
                switch (n.kind) {
                    case Pattern.DONE:
                        return callCont(next, pos);
                    case Pattern.SEQ:
                        n = n.next;
                        continue;
                    case Pattern.LIT: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if ((n.flags & Pattern.CANON_EQ) != 0) {
                            int canonNext = Pattern.canonMatch(text, pos, regionEnd, n.a, n.flags);
                            if (canonNext < 0) return false;
                            pos = canonNext;
                            n = n.next;
                            continue;
                        }
                        if (!Pattern.sameChar(c, n.a, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.ANY: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if ((n.flags & Pattern.DOTALL) == 0 && Pattern.isLineTerm(c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.KIND: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if (!Pattern.isKind(n.a, c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.CLASS: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if (!Pattern.inClass(n, c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.PROP: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if (!Pattern.inProp(n, c)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.GRAPHEME: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        pos = Pattern.graphemeEnd(text, pos, regionEnd);
                        n = n.next;
                        continue;
                    }
                    case Pattern.GB: {
                        if (!Pattern.graphemeBound(text, pos, low, high)) return false;
                        n = n.next;
                        continue;
                    }
                    case Pattern.LINEBREAK: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        if (text.charAt(pos) == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') {
                            pos += 2;
                        } else {
                            int c = Pattern.cpAt(text, pos, regionEnd);
                            if (!Pattern.isKind('v', c, n.flags)) return false;
                            pos += c > 0xFFFF ? 2 : 1;
                        }
                        n = n.next;
                        continue;
                    }
                    case Pattern.GROUP_START: {
                        save(n.a);
                        gStart[n.a] = pos;
                        gEnd[n.a] = -1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.GROUP_END: {
                        save(n.a);
                        gEnd[n.a] = pos;
                        n = n.next;
                        continue;
                    }
                    case Pattern.BACKREF: {
                        int g = n.a;
                        if (g > pattern.groupCount || gStart[g] < 0 || gEnd[g] < 0) return false;
                        int gs = gStart[g], ge = gEnd[g];
                        int gl = ge - gs;
                        if (pos + gl > regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        for (int i = 0; i < gl; i++) {
                            if (!Pattern.sameChar(text.charAt(gs + i), text.charAt(pos + i), n.flags)) return false;
                        }
                        pos += gl;
                        n = n.next;
                        continue;
                    }
                    case Pattern.ANCHOR: {
                        if (!checkAnchor(n.a, pos, n.flags, low, high)) return false;
                        n = n.next;
                        continue;
                    }
                    case Pattern.BRANCH: {
                        Cont after = n.next == null ? next : new Cont(n.next, next);
                        int mark = undoLen;
                        if (matchNode(n.child, pos, after, 0)) return true;
                        rollback(mark);
                        return matchNode(n.alt, pos, after, 0);
                    }
                    case Pattern.QUANT: {
                        Cont after = n.next == null ? next : new Cont(n.next, next);
                        return stepQuant(n, pos, after, 0, -1);
                    }
                    case Pattern.ATOMIC: {
                        int savedTarget = targetEnd;
                        targetEnd = -1;
                        boolean ok = matchNode(n.child, pos, null, 0);
                        targetEnd = savedTarget;
                        if (!ok) return false;
                        pos = matchPos;
                        n = n.next;
                        continue;
                    }
                    case Pattern.LOOK: {
                        int kind = n.a;
                        boolean posLook = (kind & 1) == 0;
                        boolean found = false;
                        int savedTarget = targetEnd;
                        int savedMatch = matchPos;
                        int mark = undoLen;
                        if (kind < 2) {
                            targetEnd = -1;
                            found = matchNode(n.child, pos, null, 0);
                        } else {
                            int minL = Pattern.minLen(n.child);
                            int maxL = Pattern.maxLen(n.child);
                            int lo = maxL < 0 ? low : Math.max(low, pos - maxL);
                            int hi = Math.max(low - 1, pos - minL);
                            targetEnd = pos;
                            for (int start = hi; start >= lo; start--) {
                                int m2 = undoLen;
                                if (matchNode(n.child, start, null, 0)) {
                                    found = true;
                                    break;
                                }
                                rollback(m2);
                            }
                        }
                        targetEnd = savedTarget;
                        matchPos = savedMatch;
                        if (found != posLook) {
                            rollback(mark);
                            return false;
                        }
                        if (!found) rollback(mark);
                        n = n.next;
                        continue;
                    }
                }
            }
            return callCont(next, pos);
        } finally {
            depth--;
        }
    }

    private boolean isWord(int i, int flags, int low, int high) {
        return i >= low && i < high && Pattern.isKind('w', text.charAt(i), flags);
    }

    private boolean checkAnchor(int kind, int pos, int flags, int low, int high) {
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
                if (pos == endBound) {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if (pos == endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) return true;
                if ((flags & Pattern.UNIX_LINES) == 0 && pos == endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') return true;
                return false;
            case '^':
                if (pos == startBound) return true;
                if (!multi) return false;
                if (pos > startBound && pos < endBound) {
                    char prev = text.charAt(pos - 1);
                    if (prev == '\r' && text.charAt(pos) == '\n') return false;
                    return Pattern.isLineTerm(prev, flags);
                }
                return false;
            case '$':
                if (pos == endBound) {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if (multi) {
                    char c = text.charAt(pos);
                    if (c == '\n' && pos > startBound && text.charAt(pos - 1) == '\r' && (flags & Pattern.UNIX_LINES) == 0) return false;
                    return Pattern.isLineTerm(c, flags);
                }
                if (pos == endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) return true;
                if ((flags & Pattern.UNIX_LINES) == 0 && pos == endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') return true;
                return false;
            case 'b': {
                boolean yes = isWord(pos - 1, flags, low, high) != isWord(pos, flags, low, high);
                if (yes && pos == endBound) requireEnd = true;
                return yes;
            }
            case 'B': {
                boolean yes = isWord(pos - 1, flags, low, high) == isWord(pos, flags, low, high);
                if (yes && pos == endBound) requireEnd = true;
                return yes;
            }
            case 'G': return pos == (lastEnd < 0 ? regionStart : lastEnd);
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
        sb.append(text, appendPos, gStart[0]);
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
                    Integer idx = pattern.namedGroups.get(name);
                    if (idx == null) Fail.argument("No group with name {" + name + "}");
                    String g = group(idx.intValue());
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
        appendPos = gEnd[0];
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
