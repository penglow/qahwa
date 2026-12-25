package java.lang;

class String$CaseInsensitiveComparator implements Comparator<String>, java.io.Serializable { //@2133
    public int compare(String s1, String s2) {
        Chars a = s1.value; //@2140
        Chars b = s2.value; //@2141
        return s1.compareToIgnoreCase(s2);
    }
}
