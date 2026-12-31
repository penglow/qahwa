package java.util.regex;

public final class Matcher implements MatchResult {
    private Pattern pattern;
    private CharSequence text;
    private int regionStart;
    private int regionEnd;
    private int appendPos;
    private int lastEnd = -1;
    private int gbLast = -1;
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
        gbLast = -1;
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
        int g = pattern.groupIndexOf(name);
        if (g < 0) Fail.argument("No group with name <" + name + ">");
        return g;
    }

    public boolean hasMatch() {
        return matched;
    }

    public boolean requireEnd() {
        return requireEnd;
    }

    public String toString() {
        String last = matched ? group() : "";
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

    private boolean runFrom(int pos, int mustEnd, boolean clear) {
        if (clear) clearGroups();
        undoLen = 0;
        hitEnd = false;
        requireEnd = false;
        targetEnd = mustEnd;
        depth = 0;
        if (matchNode(pattern.root, pos, null, 0)) {
            gStart[0] = pos;
            gEnd[0] = matchPos;
            lastEnd = matchPos;
            gbLast = matchPos;
            matched = true;
            return true;
        }
        rollback(0);
        matched = false;
        return false;
    }

    public boolean matches() {
        return runFrom(regionStart, regionEnd, true);
    }

    public boolean lookingAt() {
        return runFrom(regionStart, -1, true);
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
        clearGroups();
        int startBound = anchoringBounds ? regionStart : 0;
        if (pattern.root.kind == Pattern.ANCHOR && (pattern.root.a == 'A' || pattern.root.a == '^' && (pattern.root.flags & Pattern.MULTILINE) == 0)) {
            if (start != startBound) {
                hitEnd = false;
                requireEnd = false;
                return false;
            }
            return runFrom(start, -1, false);
        }
        int maxStart = regionEnd - Pattern.searchMinLen(pattern.root);
        if (maxStart < start) {
            hitEnd = true;
            requireEnd = false;
            return false;
        }
        boolean anyReq = false;
        boolean skipPair = !(pattern.root.kind == Pattern.LOOK && pattern.root.a >= 2 && pattern.root.child != null
            && pattern.root.child.kind == Pattern.ANY
            && (pattern.root.next == null || pattern.root.next.kind == Pattern.DONE || pattern.root.next.kind == Pattern.ANY || pattern.root.next.kind == Pattern.QUANT));
        for (int i = start; i <= maxStart; i++) {
            if (runFrom(i, -1, false)) return true;
            if (requireEnd) anyReq = true;
            if (skipPair && i < regionEnd && Character.isHighSurrogate(text.charAt(i)) && i + 1 < regionEnd && Character.isLowSurrogate(text.charAt(i + 1))) {
                i++;
            }
        }
        hitEnd = true;
        requireEnd = anyReq;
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
            if (c.lastPos >= 0) return stepQuant(c.node, pos, c.prev, c.count, c.lastPos);
            Cont after = c.node.next == null ? c.prev : new Cont(c.node.next, c.prev);
            return stepQuant(c.node, pos, after, 0, -1);
        }
        return matchNode(c.node, pos, c.prev, 0);
    }

    private static boolean isSingleNode(Pattern.Node c) {
        if (c == null) return false;
        int k = c.kind;
        if (k == Pattern.LIT) return (c.flags & Pattern.CANON_EQ) == 0;
        return k == Pattern.ANY || k == Pattern.KIND || k == Pattern.CLASS || k == Pattern.PROP || k == Pattern.LINEBREAK || k == Pattern.GRAPHEME;
    }

    private static boolean isSimpleAtom(Pattern.Node c, int min, int max) {
        return c != null && c.next == null && isSingleNode(c);
    }

    private static boolean isSimpleAtom(Pattern.Node c) {
        return isSimpleAtom(c, 1, -1);
    }

    private boolean splitPairAtEnd(int pos) {
        return pos + 1 == regionEnd && regionEnd < text.length()
            && Character.isHighSurrogate(text.charAt(pos)) && Character.isLowSurrogate(text.charAt(pos + 1));
    }

    private int stepSimple(Pattern.Node c, int pos) {
        return stepSimple(c, pos, false);
    }

    private int stepSimple(Pattern.Node c, int pos, boolean allowSplit) {
        if (pos >= regionEnd) {
            hitEnd = true;
            return -1;
        }
        if (!allowSplit && c.kind != Pattern.LIT && splitPairAtEnd(pos)) {
            hitEnd = true;
            return -1;
        }
        switch (c.kind) {
            case Pattern.LIT: {
                int cp = Pattern.cpAt(text, pos, regionEnd);
                return Pattern.sameChar(cp, c.a, c.flags) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.ANY: {
                int cp = Pattern.cpAt(text, pos, regionEnd);
                if ((c.flags & Pattern.CANON_EQ) != 0 && cp == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return -1;
                return (c.flags & Pattern.DOTALL) != 0 || !Pattern.isLineTerm(cp, c.flags) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.KIND: {
                int cp = Pattern.cpAt(text, pos, regionEnd);
                return Pattern.isKind(c.a, cp, c.flags) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.CLASS: {
                int cp = Pattern.cpAt(text, pos, regionEnd);
                if ((c.flags & Pattern.CANON_EQ) != 0 && cp == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return -1;
                return Pattern.inClass(c, cp, c.flags) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.PROP: {
                int cp = Pattern.cpAt(text, pos, regionEnd);
                if ((c.flags & Pattern.CANON_EQ) != 0 && cp == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return -1;
                return Pattern.inProp(c, cp) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.LINEBREAK: {
                if (text.charAt(pos) == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return pos + 2;
                int cp = Pattern.cpAt(text, pos, regionEnd);
                return Pattern.isKind('v', cp, c.flags) ? pos + (cp > 0xFFFF ? 2 : 1) : -1;
            }
            case Pattern.GRAPHEME:
                return Pattern.graphemeEnd(text, pos, regionEnd);
            default:
                return -1;
        }
    }

    private int prevPos(int cur, int start) {
        if (cur - 2 >= start && Character.isLowSurrogate(text.charAt(cur - 1)) && Character.isHighSurrogate(text.charAt(cur - 2))) return cur - 2;
        return cur - 1;
    }

    private boolean stepSimpleQuant(Pattern.Node q, int pos, Cont next) {
        Pattern.Node child = q.child;
        int min = q.min, max = q.max, mode = q.mode;
        boolean setGb = max >= 0 && min < max;
        if (mode == 2) {
            int n = 0, cur = pos;
            while (max < 0 || n < max) {
                int np = stepSimple(child, cur);
                if (np < 0) break;
                cur = np;
                n++;
            }
            if (setGb) gbLast = cur;
            return n >= min && callCont(next, cur);
        }
        if (mode == 1) {
            int n = 0, cur = pos;
            while (n < min) {
                int np = stepSimple(child, cur);
                if (np < 0) return false;
                cur = np;
                n++;
            }
            while (true) {
                if (setGb) gbLast = cur;
                if (callCont(next, cur)) return true;
                if (max >= 0 && n >= max) return false;
                int np = stepSimple(child, cur);
                if (np < 0) return false;
                cur = np;
                n++;
            }
        }
        // Greedy: for single-code-point atoms, backtrack without allocating an ends array.
        boolean oneCp = child.kind != Pattern.LINEBREAK && child.kind != Pattern.GRAPHEME;
        if (oneCp) {
            int n = 0, cur = pos;
            while (max < 0 || n < max) {
                int np = stepSimple(child, cur, max < 0);
                if (np < 0) break;
                cur = np;
                n++;
            }
            if (setGb) gbLast = cur;
            if (n < min) return false;
            while (n >= min) {
                if (callCont(next, cur)) return true;
                if (n == min) break;
                cur = prevPos(cur, pos);
                n--;
            }
            return false;
        }
        int[] ends = new int[8];
        int n = 0, cur = pos;
        while (max < 0 || n < max) {
            int np = stepSimple(child, cur);
            if (np < 0) break;
            if (n == ends.length) {
                int[] a = new int[n * 2];
                System.arraycopy(ends, 0, a, 0, n);
                ends = a;
            }
            ends[n++] = cur = np;
        }
        if (setGb) gbLast = cur;
        if (n < min) return false;
        for (int i = n; i >= min; i--) {
            if (callCont(next, i == 0 ? pos : ends[i - 1])) return true;
        }
        return false;
    }

    private boolean stepSimpleGroupQuant(Pattern.Node q, int pos, Cont next) {
        Pattern.Node gs = q.child;
        if (gs == null || gs.kind != Pattern.GROUP_START) return false;
        Pattern.Node atom = gs.next;
        if (atom == null || atom.next == null || atom.next.kind != Pattern.GROUP_END || atom.next.next != null) return false;
        if (!isSingleNode(atom) || atom.kind == Pattern.GRAPHEME) return false;
        // Handle (atom)*, (atom)+, (atom)?, (atom){n,m} iteratively without recursing per char.
        int g = gs.a, min = q.min, max = q.max, mode = q.mode;
        boolean setGb = max >= 0 && min < max;
        int startMark = undoLen;
        if (atom.kind == Pattern.LINEBREAK) {
            int[] starts = new int[8], ends = new int[8];
            int n = 0, cur = pos;
            while (max < 0 || n < max) {
                int np = stepSimple(atom, cur);
                if (np < 0) break;
                if (n == ends.length) {
                    int[] a = new int[n * 2], b = new int[n * 2];
                    System.arraycopy(starts, 0, a, 0, n);
                    System.arraycopy(ends, 0, b, 0, n);
                    starts = a; ends = b;
                }
                starts[n] = cur; ends[n] = cur = np; n++;
            }
            if (setGb) gbLast = cur;
            if (n < min) return false;
            if (mode == 2) {
                if (n > 0) { save(g); gStart[g] = starts[n - 1]; gEnd[g] = ends[n - 1]; }
                if (callCont(next, cur)) return true;
                rollback(startMark);
                return false;
            }
            int from = mode == 1 ? min : n, to = mode == 1 ? n : min, step = mode == 1 ? 1 : -1;
            for (int i = from; mode == 1 ? i <= to : i >= to; i += step) {
                int afterMark = undoLen;
                if (i > 0) { save(g); gStart[g] = starts[i - 1]; gEnd[g] = ends[i - 1]; }
                if (callCont(next, i == 0 ? pos : ends[i - 1])) return true;
                rollback(afterMark);
            }
            rollback(startMark);
            return false;
        }
        int n = 0, cur = pos, prev = pos;
        if (mode == 1) {
            while (n < min) {
                int np = stepSimple(atom, cur);
                if (np < 0) { rollback(startMark); return false; }
                prev = cur; cur = np; n++;
            }
            while (true) {
                if (setGb) gbLast = cur;
                int afterMark = undoLen;
                if (n > 0) { save(g); gStart[g] = prev; gEnd[g] = cur; }
                if (callCont(next, cur)) return true;
                rollback(afterMark);
                if (max >= 0 && n >= max) { rollback(startMark); return false; }
                int np = stepSimple(atom, cur);
                if (np < 0) { rollback(startMark); return false; }
                prev = cur; cur = np; n++;
            }
        }
        while (max < 0 || n < max) {
            int np = stepSimple(atom, cur);
            if (np < 0) break;
            prev = cur; cur = np; n++;
        }
        if (setGb) gbLast = cur;
        if (n < min) return false;
        if (mode == 2) {
            if (n > 0) { save(g); gStart[g] = prev; gEnd[g] = cur; }
            if (callCont(next, cur)) return true;
            rollback(startMark);
            return false;
        }
        while (n >= min) {
            int afterMark = undoLen;
            if (n > 0) { save(g); gStart[g] = prev; gEnd[g] = cur; }
            if (callCont(next, cur)) return true;
            rollback(afterMark);
            if (n == min) break;
            cur = prev;
            n--;
            if (n > 0) prev = prevPos(cur, pos);
        }
        rollback(startMark);
        return false;
    }

    private boolean stepQuant(Pattern.Node q, int pos, Cont next, int count, int lastPos) {
        if (isSimpleAtom(q.child, q.min, q.max)) return stepSimpleQuant(q, pos, next);
        if (q.child != null && q.child.kind == Pattern.GROUP_START) {
            Pattern.Node a = q.child.next;
            if (a != null && a.next != null && a.next.kind == Pattern.GROUP_END && a.next.next == null && isSingleNode(a) && a.kind != Pattern.GRAPHEME) {
                return stepSimpleGroupQuant(q, pos, next);
            }
        }
        if (++depth > 8000) {
            depth--;
            throw new StackOverflowError();
        }
        try {
            if (count > 0 && count >= q.min && lastPos == pos) return callCont(next, pos);
            int startMark = undoLen;
            if (q.mode == 2) {
                int savedTarget = targetEnd;
                targetEnd = -1;
                int n = 0, cur = pos;
                while (q.max < 0 || n < q.max) {
                    int mark = undoLen;
                    int prev = cur;
                    if (!matchNode(q.child, cur, null, 0)) {
                        rollback(mark);
                        break;
                    }
                    cur = matchPos;
                    n++;
                    if (cur == prev && n >= q.min) break;
                }
                targetEnd = savedTarget;
                if (n < q.min) {
                    rollback(startMark);
                    return false;
                }
                if (callCont(next, cur)) return true;
                rollback(startMark);
                return false;
            }
            if (q.mode == 1) {
                if (count >= q.min) {
                    if (callCont(next, pos)) return true;
                    rollback(startMark);
                }
                if (q.max >= 0 && count >= q.max) return false;
                Cont loop = new Cont(q, next, q.min, q.max, count + 1, pos);
                if (matchNode(q.child, pos, loop, 0)) return true;
                rollback(startMark);
                return false;
            }
            // Greedy: full CPS backtracking across child alternatives and repetitions.
            if (q.max < 0 || count < q.max) {
                Cont loop = new Cont(q, next, q.min, q.max, count + 1, pos);
                if (matchNode(q.child, pos, loop, 0)) return true;
                rollback(startMark);
            }
            if (count >= q.min) {
                if (callCont(next, pos)) return true;
                rollback(startMark);
            }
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
                            Pattern.Node[] after = new Pattern.Node[1];
                            int canonNext = Pattern.canonMatchSeq(text, pos, regionEnd, after, n);
                            if (canonNext < 0) return false;
                            pos = canonNext;
                            n = after[0];
                            continue;
                        }
                        if (!Pattern.sameChar(c, n.a, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.ANY: {
                        if (pos >= regionEnd || splitPairAtEnd(pos)) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if ((n.flags & Pattern.CANON_EQ) != 0 && c == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return false;
                        if ((n.flags & Pattern.DOTALL) == 0 && Pattern.isLineTerm(c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.KIND: {
                        if (pos >= regionEnd || splitPairAtEnd(pos)) {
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
                        if (pos >= regionEnd || splitPairAtEnd(pos)) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if ((n.flags & Pattern.CANON_EQ) != 0 && c == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return false;
                        if (!Pattern.inClass(n, c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
                        n = n.next;
                        continue;
                    }
                    case Pattern.PROP: {
                        if (pos >= regionEnd || splitPairAtEnd(pos)) {
                            hitEnd = true;
                            return false;
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if ((n.flags & Pattern.CANON_EQ) != 0 && c == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') return false;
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
                        if (pos == regionStart || pos == high) {
                            if (pos == high && high > low) {
                                hitEnd = true;
                                requireEnd = true;
                            }
                            n = n.next;
                            continue;
                        }
                        int origin = gbLast >= 0 ? gbLast : 0;
                        if (origin >= text.length()) {
                            throw new StringIndexOutOfBoundsException("Index " + origin + " out of bounds for length " + text.length());
                        }
                        int nb = Pattern.graphemeEnd(text, origin, text.length());
                        if (pos < nb) return false;
                        n = n.next;
                        continue;
                    }
                    case Pattern.LINEBREAK: {
                        if (pos >= regionEnd) {
                            hitEnd = true;
                            return false;
                        }
                        if (text.charAt(pos) == '\r' && pos + 1 < regionEnd && text.charAt(pos + 1) == '\n') {
                            Cont after = n.next == null ? next : new Cont(n.next, next);
                            int mark = undoLen;
                            if (callCont(after, pos + 2)) return true;
                            rollback(mark);
                            return callCont(after, pos + 1);
                        }
                        int c = Pattern.cpAt(text, pos, regionEnd);
                        if (!Pattern.isKind('v', c, n.flags)) return false;
                        pos += c > 0xFFFF ? 2 : 1;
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
                        int savedEnd = regionEnd;
                        boolean savedHit = hitEnd;
                        int mark = undoLen;
                        if (kind < 2) {
                            hitEnd = false;
                            targetEnd = -1;
                            if (transparentBounds) regionEnd = high;
                            found = matchNode(n.child, pos, null, 0);
                            if (found && kind == 0) gbLast = matchPos;
                            regionEnd = savedEnd;
                        } else {
                            int minL = Pattern.minLen(n.child);
                            int maxL = Pattern.maxLen(n.child);
                            int lo = maxL < 0 ? low : Math.max(low, pos - maxL);
                            int hi = Math.max(low - 1, pos - minL);
                            targetEnd = pos;
                            for (int start = hi; start >= lo; start--) {
                                int at = start;
                                if (at > low && at < high && Character.isLowSurrogate(text.charAt(at)) && Character.isHighSurrogate(text.charAt(at - 1))) {
                                    at--;
                                }
                                int m2 = undoLen;
                                if (matchNode(n.child, at, null, 0)) {
                                    found = true;
                                    break;
                                }
                                rollback(m2);
                            }
                        }
                        targetEnd = savedTarget;
                        matchPos = savedMatch;
                        boolean innerHit = hitEnd;
                        hitEnd = savedHit || innerHit;
                        if (found != posLook) {
                            if (found) undoLen = mark;
                            else rollback(mark);
                            return false;
                        }
                        if (!found) {
                            rollback(mark);
                            if (kind == 1 && innerHit && (!transparentBounds || pos >= text.length())) requireEnd = true;
                        }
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
        if (i < low || i >= high) return false;
        int c = Pattern.cpAt(text, i, high);
        if (c < 128) return c == '_' || c >= '0' && c <= '9' || (c | 32) >= 'a' && (c | 32) <= 'z';
        if (Pattern.isKind('w', c, flags)) return true;
        int t = RegexTables.category(c);
        if (t == 6 || t == 7 || t == 8) {
            while (i > low) {
                i--;
                int p = text.charAt(i);
                if (Character.isLowSurrogate((char) p) && i > low && Character.isHighSurrogate(text.charAt(i - 1))) {
                    i--;
                    p = Character.toCodePoint(text.charAt(i), text.charAt(i + 1));
                }
                int pt = RegexTables.category(p);
                if (pt != 6 && pt != 7 && pt != 8) return Pattern.isKind('w', p, flags);
            }
        }
        return false;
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
                if (pos == endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) {
                    if ((flags & Pattern.UNIX_LINES) == 0 && text.charAt(pos) == '\n' && pos > startBound && text.charAt(pos - 1) == '\r') return false;
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if ((flags & Pattern.UNIX_LINES) == 0 && pos == endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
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
                if (pos == endBound - 1 && Pattern.isLineTerm(text.charAt(pos), flags)) {
                    if ((flags & Pattern.UNIX_LINES) == 0 && text.charAt(pos) == '\n' && pos > startBound && text.charAt(pos - 1) == '\r') return false;
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                if ((flags & Pattern.UNIX_LINES) == 0 && pos == endBound - 2 && text.charAt(pos) == '\r' && text.charAt(pos + 1) == '\n') {
                    hitEnd = true;
                    requireEnd = true;
                    return true;
                }
                return false;
            case 'b': {
                if (pos == high) {
                    hitEnd = true;
                    requireEnd = true;
                }
                return isWord(pos - 1, flags, low, high) != isWord(pos, flags, low, high);
            }
            case 'B': {
                if (pos == high) {
                    hitEnd = true;
                    requireEnd = true;
                }
                return isWord(pos - 1, flags, low, high) == isWord(pos, flags, low, high);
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
