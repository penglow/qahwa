package java.util;

public final class Scanner implements Iterator<String>, java.io.Closeable {
    StringBuilder text = new StringBuilder();
    int at;
    Reader source;
    boolean end;
    boolean closed;
    int from, to;
    ScannerDelimiter delimiter;
    private java.util.regex.MatchResult lastMatch;
    private int cacheKind, cacheRadix, cacheTo;
    // The radix of the last look at a number: what `hasNextInt` found counts only for this one.
    private int radix;
    private String cacheValue;
    private boolean lineReady;
    private char[] input = new char[1024];

    public Scanner(String source) {
        if (source == null) Fail.nothing(null);
        this.source = new StringReader(source);
    }

    public Scanner(java.io.InputStream source) {
        this.source = new InputStreamReader(source);
    }

    private static Reader make(java.io.InputStream source, String charsetName) {
        if (source == null) Fail.nothing("source");
        if (charsetName == null) Fail.nothing("charsetName");
        try {
            return new InputStreamReader(source, java.nio.charset.Charset.forName(charsetName));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(e.toString());
        }
    }

    public Scanner(java.io.InputStream source, String charsetName) {
        this.source = make(source, charsetName);
    }

    public Scanner(java.io.InputStream source, java.nio.charset.Charset charset) {
        if (source == null) Fail.nothing("source");
        if (charset == null) Fail.nothing("charset");
        this.source = new InputStreamReader(source, charset);
    }

    public Scanner(Readable source) {
        if (source == null) Fail.nothing("source");
        if (source instanceof Reader) {
            this.source = (Reader) source;
        } else {
            this.source = new ReadableReader(source);
        }
    }

    static class ReadableReader extends Reader {
        private final Readable in;

        ReadableReader(Readable in) {
            this.in = in;
        }

        public int read(char[] cbuf, int off, int len) throws java.io.IOException {
            if (len == 0) return 0;
            java.nio.CharBuffer cb = java.nio.CharBuffer.allocate(len);
            int n = in.read(cb);
            if (n < 0) return -1;
            int k = cb.position();
            if (k == 0) return 0;
            cb.position = 0;
            cb.get(cbuf, off, k > len ? len : k);
            return k > len ? len : k;
        }

        public void close() { }
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("Scanner closed");
    }

    boolean more() {
        if (end) return false;
        int n;
        try {
            n = source.read(input, 0, input.length);
        } catch (java.io.IOException e) {
            end = true;
            return false;
        }
        if (n < 0) {
            end = true;
            return false;
        }
        if (n == 0) return false;
        text.append(input, 0, n);
        return true;
    }

    private boolean token() {
        if (delimiter != null) return delimiter.token(this);
        int p = at;
        while (true) {
            while (p < text.length() && Character.isWhitespace(text.charAt(p))) p++;
            if (p < text.length()) break;
            if (!more()) {
                from = to = -1;
                return false;
            }
        }
        int start = p;
        while (true) {
            while (p < text.length() && !Character.isWhitespace(text.charAt(p))) p++;
            if (p < text.length()) break;
            if (!more()) break;
        }
        from = start;
        to = p;
        return true;
    }

    private void drop() {
        if (at > 512) {
            text.delete(0, at);
            at = 0;
        }
    }

    private void throwFor(boolean missing) {
        if (missing) throw new NoSuchElementException(); //@975
        throw new InputMismatchException(); //@977
    }

    public boolean hasNext() {
        ensureOpen();
        return token();
    }

    public String next() {
        ensureOpen();
        cacheKind = 0;
        lineReady = false;
        if (!token()) {
            at = text.length();
            lastMatch = null;
            throwFor(true); //@1516
        }
        String s = text.substring(from, to);
        lastMatch = new TokenMatch(s, from, to);
        at = to;
        drop();
        return s;
    }

    public boolean hasNextLine() {
        ensureOpen();
        cacheKind = 0;
        boolean found = at < text.length() || more();
        lineReady = found;
        return found;
    }

    public String nextLine() {
        if (!lineReady) {
            ensureOpen();
            if (!hasNextLine()) throw new NoSuchElementException("No line found"); //@1690
        }
        cacheKind = 0;
        int p = at;
        while (true) {
            if (p < text.length()) {
                char c = text.charAt(p);
                if (c == '\n' || c == '\u2028' || c == '\u2029' || c == '\u0085') {
                    String s = text.substring(at, p);
                    at = p + 1;
                    lineReady = false;
                    drop();
                    return s;
                }
                if (c == '\r') {
                    if (p + 1 == text.length() && !end) {
                        if (more()) continue;
                    }
                    boolean lf = p + 1 < text.length() && text.charAt(p + 1) == '\n';
                    String s = text.substring(at, p);
                    at = p + (lf ? 2 : 1);
                    lineReady = false;
                    drop();
                    return s;
                }
                p++;
                continue;
            }
            if (!more()) {
                String s = text.substring(at, p);
                at = p;
                lineReady = false;
                drop();
                return s;
            }
        }
    }

    private static boolean digit(char c, int radix) {
        return Character.digit(c, 10) >= 0 || Character.digit(c, radix) >= 0;
    }

    private String integer(int radix) {
        int i = from, n = to;
        if (i >= n) return null;
        char first = text.charAt(i);
        if (first == '+' || first == '-') i++;
        if (i >= n) return null;
        boolean comma = false;
        for (int j = i; j < n; j++) {
            if (text.charAt(j) == ',') {
                comma = true;
                break;
            }
        }
        if (!comma) {
            for (int j = i; j < n; j++) if (!digit(text.charAt(j), radix)) return null;
            return text.substring(from, to);
        }
        int start = i;
        boolean firstGroup = true;
        while (i < n) {
            int len = 0;
            while (i < n && text.charAt(i) != ',') {
                if (!digit(text.charAt(i), radix)) return null;
                len++;
                i++;
            }
            if (firstGroup) {
                if (len < 1 || len > 3) return null;
                char c = text.charAt(start);
                if (c == '0' || Character.digit(c, 10) < 0) return null;
                firstGroup = false;
            } else if (len != 3) {
                return null;
            }
            if (i < n) {
                i++;
                if (i >= n) return null;
            }
        }
        StringBuilder b = new StringBuilder();
        for (int j = from; j < to; j++) {
            char c = text.charAt(j);
            if (c != ',') b.append(c);
        }
        return b.toString();
    }

    private String decimal() {
        int i = from, n = to;
        if (i >= n) return null;
        char first = text.charAt(i);
        if (first == '+' || first == '-') i++;
        int rest = n - i;
        if (rest == 3 && text.charAt(i) == 'N' && text.charAt(i + 1) == 'a' && text.charAt(i + 2) == 'N') return text.substring(from, to);
        if (rest == 8 && text.charAt(i) == 'I' && text.charAt(i + 1) == 'n' && text.charAt(i + 2) == 'f' && text.charAt(i + 3) == 'i'
            && text.charAt(i + 4) == 'n' && text.charAt(i + 5) == 'i' && text.charAt(i + 6) == 't' && text.charAt(i + 7) == 'y') return text.substring(from, to);
        if (i + 1 < n && text.charAt(i) == '0' && (text.charAt(i + 1) | 32) == 'x') {
            i += 2;
            while (i < n && Character.digit(text.charAt(i), 16) >= 0) i++;
            if (i >= n || text.charAt(i) != '.') return null;
            i++;
            int frac = 0;
            while (i < n && Character.digit(text.charAt(i), 16) >= 0) {
                frac++;
                i++;
            }
            if (frac == 0 || i >= n || (text.charAt(i) | 32) != 'p') return null;
            i++;
            if (i < n && (text.charAt(i) == '+' || text.charAt(i) == '-')) i++;
            int exp = 0;
            while (i < n) {
                if (Character.digit(text.charAt(i), 10) < 0) return null;
                exp++;
                i++;
            }
            if (exp == 0) return null;
            return text.substring(from, to);
        }
        boolean comma = false;
        for (int j = i; j < n; j++) {
            if (text.charAt(j) == ',') {
                comma = true;
                break;
            }
        }
        int digits = 0;
        if (comma) {
            boolean firstGroup = true;
            int pos = i;
            while (pos < n) {
                char c = text.charAt(pos);
                if (c == '.' || c == 'e' || c == 'E') break;
                int len = 0;
                while (pos < n) {
                    c = text.charAt(pos);
                    if (c == ',' || c == '.' || c == 'e' || c == 'E') break;
                    if (Character.digit(c, 10) < 0) return null;
                    len++;
                    pos++;
                }
                if (firstGroup) {
                    if (len < 1 || len > 3) return null;
                    if (text.charAt(pos - len) == '0') return null;
                    firstGroup = false;
                } else if (len != 3) {
                    return null;
                }
                digits += len;
                if (pos < n && text.charAt(pos) == ',') {
                    pos++;
                    if (pos >= n || text.charAt(pos) == '.' || text.charAt(pos) == 'e' || text.charAt(pos) == 'E') return null;
                } else {
                    break;
                }
            }
            i = pos;
        } else {
            while (i < n) {
                if (Character.digit(text.charAt(i), 10) < 0) break;
                digits++;
                i++;
            }
        }
        int fraction = 0;
        if (i < n && text.charAt(i) == '.') {
            i++;
            while (i < n) {
                if (Character.digit(text.charAt(i), 10) < 0) break;
                fraction++;
                i++;
            }
        }
        if (digits == 0 && fraction == 0) return null;
        if (i < n && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
            i++;
            if (i < n && (text.charAt(i) == '+' || text.charAt(i) == '-')) i++;
            int exp = 0;
            while (i < n) {
                if (Character.digit(text.charAt(i), 10) < 0) return null;
                exp++;
                i++;
            }
            if (exp == 0) return null;
        }
        if (i != n) return null;
        StringBuilder b = new StringBuilder();
        for (int j = from; j < to; j++) {
            char c = text.charAt(j);
            if (c == ',') continue;
            int d = Character.digit(c, 10);
            if (d >= 0) b.append((char) ('0' + d));
            else b.append(c);
        }
        return b.toString();
    }

    private String next(int radix) {
        if (!token()) {
            at = text.length();
            cacheKind = 0;
            throwFor(true); //@1632
        }
        at = from;
        String s = integer(radix);
        if (s == null) {
            cacheKind = 0;
            throwFor(false); //@1632
        }
        return s;
    }

    public boolean hasNextInt() {
        ensureOpen();
        lineReady = false;
        return hasInt(10);
    }

    public boolean hasNextInt(int radix) {
        if (radix < 2 || radix > 36) Fail.argument("radix:" + radix);
        ensureOpen();
        lineReady = false;
        return hasInt(radix);
    }

    private boolean hasInt(int radix) {
        this.radix = radix;
        if (!token()) {
            return false;
        }
        String s = integer(radix);
        if (s == null) {
            return false;
        }
        try {
            Integer.parseInt(s, radix);
            cacheKind = 1;
            cacheRadix = radix;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public int nextInt() {
        return nextInt(10); //@2251
    }

    public int nextInt(int radix) {
        if (radix < 2 || radix > 36) Fail.argument("radix:" + radix);
        lineReady = false;
        ensureOpen();
        if (cacheKind == 1 && this.radix == radix) {
            int v = Integer.parseInt(cacheValue, cacheRadix);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        String s = next(radix); //@2297
        try {
            int v = Integer.parseInt(s, radix);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage()); //@2303
        }
    }

    public boolean hasNextLong() {
        ensureOpen();
        lineReady = false;
        return hasLong();
    }

    private boolean hasLong() {
        radix = 10;
        if (!token()) {
            return false;
        }
        String s = integer(10);
        if (s == null) {
            return false;
        }
        try {
            Long.parseLong(s, 10);
            cacheKind = 2;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public long nextLong() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 2) {
            long v = Long.parseLong(cacheValue, 10);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = integer(10);
        if (s == null) throw new InputMismatchException();
        try {
            long v = Long.parseLong(s, 10);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage());
        }
    }

    public boolean hasNextShort() {
        ensureOpen();
        lineReady = false;
        return hasShort();
    }

    private boolean hasShort() {
        radix = 10;
        if (!token()) {
            return false;
        }
        String s = integer(10);
        if (s == null) {
            return false;
        }
        try {
            Short.parseShort(s, 10);
            cacheKind = 3;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public short nextShort() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 3) {
            short v = Short.parseShort(cacheValue, 10);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = integer(10);
        if (s == null) throw new InputMismatchException();
        try {
            short v = Short.parseShort(s, 10);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage());
        }
    }

    public boolean hasNextByte() {
        ensureOpen();
        lineReady = false;
        return hasByte();
    }

    private boolean hasByte() {
        radix = 10;
        if (!token()) {
            return false;
        }
        String s = integer(10);
        if (s == null) {
            return false;
        }
        try {
            Byte.parseByte(s, 10);
            cacheKind = 4;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public byte nextByte() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 4) {
            byte v = Byte.parseByte(cacheValue, 10);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = integer(10);
        if (s == null) throw new InputMismatchException();
        try {
            byte v = Byte.parseByte(s, 10);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage());
        }
    }

    public boolean hasNextDouble() {
        ensureOpen();
        lineReady = false;
        radix = 10;
        if (!token()) {
            return false;
        }
        String s = decimal();
        if (s == null) {
            return false;
        }
        cacheKind = 5;
        cacheTo = to;
        cacheValue = s;
        return true;
    }

    public double nextDouble() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 5) {
            double v = Double.parseDouble(cacheValue);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = decimal();
        if (s == null) throw new InputMismatchException();
        try {
            double v = Double.parseDouble(s);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage());
        }
    }

    public boolean hasNextFloat() {
        ensureOpen();
        lineReady = false;
        radix = 10;
        if (!token()) {
            return false;
        }
        String s = decimal();
        if (s == null) {
            return false;
        }
        cacheKind = 6;
        cacheTo = to;
        cacheValue = s;
        return true;
    }

    public float nextFloat() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 6) {
            float v = Float.parseFloat(cacheValue);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = decimal();
        if (s == null) throw new InputMismatchException();
        try {
            float v = Float.parseFloat(s);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException(e.getMessage());
        }
    }

    public boolean hasNextBoolean() {
        ensureOpen();
        lineReady = false;
        if (!token()) return false;
        String s = text.substring(from, to);
        boolean v;
        if (s.equalsIgnoreCase("true")) v = true;
        else if (s.equalsIgnoreCase("false")) v = false;
        else return false;
        cacheKind = 7;
        cacheTo = to;
        cacheValue = v ? "true" : "false";
        return true;
    }

    public boolean nextBoolean() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 7) {
            boolean v = cacheValue.equalsIgnoreCase("true");
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = text.substring(from, to);
        boolean v;
        if (s.equalsIgnoreCase("true")) v = true;
        else if (s.equalsIgnoreCase("false")) v = false;
        else throw new InputMismatchException();
        at = to;
        drop();
        return v;
    }

    public Scanner useDelimiter(String pattern) {
        if (pattern == null) Fail.nothing("Cannot invoke \"String.isEmpty()\" because \"this.pattern\" is null");
        delimiter = new ScannerRegex(pattern);
        return this;
    }

    public Scanner useDelimiter(java.util.regex.Pattern pattern) {
        if (pattern == null) Fail.nothing("pattern");
        delimiter = new ScannerRegex(pattern);
        return this;
    }

    public java.util.regex.Pattern delimiter() {
        if (delimiter instanceof ScannerRegex) return ((ScannerRegex) delimiter).pattern;
        return java.util.regex.Pattern.compile("\\p{javaWhitespace}+");
    }

    public boolean hasNext(String pattern) {
        return hasNext(java.util.regex.Pattern.compile(pattern));
    }

    static final class TokenMatch implements java.util.regex.MatchResult {
        final String s;
        final int from, to;
        TokenMatch(String s, int from, int to) { this.s = s; this.from = from; this.to = to; }
        public int start() { return from; }
        public int start(int g) { if (g != 0) Fail.bounds("No group " + g); return from; }
        public int end() { return to; }
        public int end(int g) { if (g != 0) Fail.bounds("No group " + g); return to; }
        public String group() { return s; }
        public String group(int g) { if (g != 0) Fail.bounds("No group " + g); return s; }
        public int groupCount() { return 0; }
        public Map<String, Integer> namedGroups() { return Collections.emptyMap(); }
        public boolean hasMatch() { return true; }
    }

    public boolean hasNext(java.util.regex.Pattern pattern) {
        ensureOpen();
        if (pattern == null) Fail.nothing("pattern");
        cacheKind = 0;
        lastMatch = null;
        if (!token()) return false;
        java.util.regex.Matcher m = pattern.matcher(text);
        m.region(from, to);
        return m.matches();
    }

    public String next(String pattern) {
        return next(java.util.regex.Pattern.compile(pattern));
    }

    public String next(java.util.regex.Pattern pattern) {
        ensureOpen();
        if (pattern == null) Fail.nothing("pattern");
        cacheKind = 0;
        lineReady = false;
        if (!token()) {
            at = text.length();
            lastMatch = null;
            throwFor(true);
        }
        java.util.regex.Matcher m = pattern.matcher(text);
        m.region(from, to);
        if (!m.matches()) {
            lastMatch = null;
            throwFor(false);
        }
        lastMatch = m.toMatchResult();
        String s = text.substring(from, to);
        at = to;
        drop();
        return s;
    }

    public Scanner skip(String pattern) {
        return skip(java.util.regex.Pattern.compile(pattern));
    }

    public Scanner skip(java.util.regex.Pattern pattern) {
        ensureOpen();
        if (pattern == null) Fail.nothing("pattern");
        cacheKind = 0;
        lineReady = false;
        java.util.regex.Matcher m = pattern.matcher(text);
        while (true) {
            m.region(at, text.length());
            m.useTransparentBounds(true);
            m.useAnchoringBounds(false);
            if (m.lookingAt()) {
                if (m.hitEnd() && !end && more()) {
                    m.reset(text);
                    continue;
                }
                lastMatch = m.toMatchResult();
                from = m.start();
                to = m.end();
                at = to;
                drop();
                return this;
            }
            if (end || !more()) {
                lastMatch = null;
                throw new NoSuchElementException();
            }
            m.reset(text);
        }
    }

    public String findInLine(String pattern) {
        return findInLine(java.util.regex.Pattern.compile(pattern));
    }

    public String findInLine(java.util.regex.Pattern pattern) {
        ensureOpen();
        if (pattern == null) Fail.nothing("pattern");
        cacheKind = 0;
        lineReady = false;
        int lineEnd;
        while (true) {
            lineEnd = at;
            while (lineEnd < text.length() && text.charAt(lineEnd) != '\n' && text.charAt(lineEnd) != '\r'
                && text.charAt(lineEnd) != '\u0085' && text.charAt(lineEnd) != '\u2028' && text.charAt(lineEnd) != '\u2029') lineEnd++;
            if (lineEnd < text.length() || end || !more()) break;
        }
        java.util.regex.Matcher m = pattern.matcher(text);
        m.region(at, lineEnd);
        m.useTransparentBounds(true);
        m.useAnchoringBounds(false);
        if (!m.find()) {
            lastMatch = null;
            return null;
        }
        lastMatch = m.toMatchResult();
        from = m.start();
        to = m.end();
        at = to;
        String res = lastMatch.group();
        drop();
        return res;
    }

    public String findWithinHorizon(String pattern, int horizon) {
        return findWithinHorizon(java.util.regex.Pattern.compile(pattern), horizon);
    }

    public String findWithinHorizon(java.util.regex.Pattern pattern, int horizon) {
        ensureOpen();
        if (pattern == null) Fail.nothing("pattern");
        if (horizon < 0) Fail.argument("horizon < 0");
        cacheKind = 0;
        lineReady = false;
        while (true) {
            int limit = horizon == 0 ? text.length() : Math.min(text.length(), at + horizon);
            java.util.regex.Matcher m = pattern.matcher(text);
            m.region(at, limit);
            m.useTransparentBounds(true);
            m.useAnchoringBounds(false);
            if (m.find()) {
                if ((m.hitEnd() || m.requireEnd()) && !end && (horizon == 0 || text.length() < at + horizon) && more()) continue;
                lastMatch = m.toMatchResult();
                from = m.start();
                to = m.end();
                at = to;
                String res = lastMatch.group();
                drop();
                return res;
            }
            if (end || horizon != 0 && text.length() >= at + horizon || !more()) {
                lastMatch = null;
                return null;
            }
        }
    }

    public java.util.regex.MatchResult match() {
        if (lastMatch == null) throw new IllegalStateException("No match result available");
        return lastMatch;
    }

    public java.util.stream.Stream<String> tokens() {
        return java.util.stream.StreamSupport.stream(Spliterators.spliteratorUnknownSize(new TokenIterator(this), Spliterator.ORDERED | Spliterator.NONNULL), false);
    }

    static final class TokenIterator implements Iterator<String> {
        final Scanner s;
        TokenIterator(Scanner s) { this.s = s; }
        public boolean hasNext() { return s.hasNext(); }
        public String next() { return s.next(); }
    }

    public java.util.stream.Stream<java.util.regex.MatchResult> findAll(String pattern) {
        return findAll(java.util.regex.Pattern.compile(pattern));
    }

    public java.util.stream.Stream<java.util.regex.MatchResult> findAll(java.util.regex.Pattern pattern) {
        ArrayList<java.util.regex.MatchResult> all = new ArrayList<>();
        java.util.regex.Matcher m = pattern.matcher(text);
        m.region(at, text.length());
        while (m.find()) all.add(m.toMatchResult());
        if (all.size() > 0) at = all.get(all.size() - 1).end();
        return all.stream();
    }

    public Scanner useLocale(Locale locale) {
        if (locale == null) Fail.nothing("Cannot invoke \"java.util.Locale.equals(Object)\" because \"locale\" is null");
        return this;
    }

    public void close() {
        if (closed) return;
        closed = true;
        if (source != null) {
            try {
                source.close();
            } catch (java.io.IOException e) {
            }
        }
    }

    public boolean hasNextBigInteger() {
        return hasNextBigInteger(10);
    }

    public boolean hasNextBigInteger(int radix) {
        if (radix < 2 || radix > 36) Fail.argument("radix:" + radix);
        ensureOpen();
        lineReady = false;
        this.radix = radix;
        if (!token()) return false;
        String s = integer(radix);
        if (s == null) return false;
        try {
            new BigInteger(s, radix);
            cacheKind = 8;
            cacheRadix = radix;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public BigInteger nextBigInteger() {
        return nextBigInteger(10);
    }

    public BigInteger nextBigInteger(int radix) {
        if (radix < 2 || radix > 36) Fail.argument("radix:" + radix);
        lineReady = false;
        ensureOpen();
        if (cacheKind == 8 && this.radix == radix) {
            BigInteger v = new BigInteger(cacheValue, cacheRadix);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        String s = next(radix);
        try {
            BigInteger v = new BigInteger(s, radix);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException();
        }
    }

    public boolean hasNextBigDecimal() {
        ensureOpen();
        lineReady = false;
        radix = 10;
        if (!token()) return false;
        String s = decimal();
        if (s == null) return false;
        try {
            new BigDecimal(s);
            cacheKind = 9;
            cacheTo = to;
            cacheValue = s;
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public BigDecimal nextBigDecimal() {
        lineReady = false;
        ensureOpen();
        if (cacheKind == 9) {
            BigDecimal v = new BigDecimal(cacheValue);
            at = cacheTo;
            cacheKind = 0;
            drop();
            return v;
        }
        cacheKind = 0;
        if (!token()) {
            at = text.length();
            throw new NoSuchElementException();
        }
        at = from;
        String s = decimal();
        if (s == null) throw new InputMismatchException();
        try {
            BigDecimal v = new BigDecimal(s);
            at = to;
            drop();
            return v;
        } catch (NumberFormatException e) {
            throw new InputMismatchException();
        }
    }

    public native boolean hasNextByte(int radix);
    public native byte nextByte(int radix);
    public native boolean hasNextShort(int radix);
    public native short nextShort(int radix);
    public native boolean hasNextLong(int radix);
    public native long nextLong(int radix);
    public native Scanner useRadix(int radix);
    public native int radix();
    public native Locale locale();
    public native Scanner reset();
    public native java.io.IOException ioException();
    public void remove() {
        Fail.unsupported(null); //@1528
    }
}
