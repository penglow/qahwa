import java.util.StringJoiner;

// StringJoiner: delimiters, prefix, suffix, empty value, merge and length.
class Joiner {
    public static void main(String[] args) {
        StringJoiner plain = new StringJoiner(",");
        System.out.println("[" + plain + "] len=" + plain.length());
        plain.add("a").add("b").add("c");
        System.out.println("[" + plain + "] len=" + plain.length());
        System.out.println("plain unchanged: " + plain.toString());

        StringJoiner bracketed = new StringJoiner(", ", "[", "]");
        System.out.println("[" + bracketed + "] len=" + bracketed.length());
        bracketed.setEmptyValue("<empty>");
        System.out.println("[" + bracketed + "] len=" + bracketed.length());
        bracketed.add("x");
        System.out.println("[" + bracketed + "] len=" + bracketed.length());

        StringJoiner nulls = new StringJoiner("|");
        nulls.add(null).add("").add("end");
        System.out.println("[" + nulls + "] len=" + nulls.length());

        StringJoiner other = new StringJoiner(";", "{", "}");
        other.add("p").add("q");
        StringJoiner merged = new StringJoiner(", ", "[", "]");
        merged.add("a");
        StringJoiner same = merged.merge(other);
        System.out.println("[" + merged + "] len=" + merged.length() + " same=" + (same == merged));

        StringJoiner intoEmpty = new StringJoiner(",", "[", "]");
        intoEmpty.merge(other);
        System.out.println("[" + intoEmpty + "] len=" + intoEmpty.length());

        StringJoiner emptyOther = new StringJoiner(":");
        merged.merge(emptyOther);
        System.out.println("[" + merged + "] len=" + merged.length());

        StringJoiner prefixed = new StringJoiner("+", "<", ">");
        prefixed.setEmptyValue("none");
        System.out.println("[" + prefixed + "] len=" + prefixed.length());
    }
}
