package qahwa;

// The strings that `intern` gives out: the constants of the program that were used so far, and what it was asked for.
class Pool {
    // By hash; a place that is taken sends the next string further on.
    static String[] all;
    static int count;

    static String intern(String s) {
        if (all == null) all = new String[64];
        // The JDK itself has used the empty text and many of one character.
        if (s.length == 0) return "";
        int c = Mem.get(s.chars(), 0);
        return find(s.length == 1 && c >= ' ' && c < 127 ? new String(s) : s);
    }

    static String find(String s) {
        int mask = all.length - 1, i = s.hashCode() & mask;
        while (all[i] != null) {
            if (all[i].equals(s)) return all[i];
            i = i + 1 & mask;
        }
        all[i] = s;
        count++;
        if (count * 2 > all.length) {
            // The stack can be full here, so `all` changes when the new table is ready.
            String[] more = new String[2 * all.length];
            mask = more.length - 1;
            for (String x : all) {
                if (x == null) continue;
                i = x.hashCode() & mask;
                while (more[i] != null) i = i + 1 & mask;
                more[i] = x;
            }
            all = more;
        }
        return s;
    }
}
