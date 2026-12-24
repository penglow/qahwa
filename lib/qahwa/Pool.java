package qahwa;

// The strings that `intern` gives out: the constants of the program and what it was asked for.
class Pool {
    // By hash; a place that is taken sends the next string further on.
    static String[] all;
    static int count;

    static String intern(String s) {
        if (all == null) {
            all = new String[64];
            String[] constants = Mem.constants();
            for (int i = 0; i < constants.length; i++) find(constants[i]);
        }
        return find(s);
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
            String[] old = all;
            all = new String[2 * old.length];
            count = 0;
            for (int j = 0; j < old.length; j++) if (old[j] != null) find(old[j]);
        }
        return s;
    }
}
