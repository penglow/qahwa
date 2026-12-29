package java.util;

public final class StringJoiner {
    private final String delimiter, prefix, suffix;
    private StringBuilder value;
    private String emptyValue;

    public StringJoiner(CharSequence delimiter) {
        this(delimiter, "", "");
    }
    public StringJoiner(CharSequence delimiter, CharSequence prefix, CharSequence suffix) {
        if (delimiter == null) Fail.nothing("The delimiter must not be null");
        if (prefix == null) Fail.nothing("The prefix must not be null");
        if (suffix == null) Fail.nothing("The suffix must not be null");
        this.delimiter = delimiter.toString();
        this.prefix = prefix.toString();
        this.suffix = suffix.toString();
        value = null;
    }
    public StringJoiner setEmptyValue(CharSequence emptyValue) {
        if (emptyValue == null) Fail.nothing("The empty value must not be null");
        this.emptyValue = emptyValue.toString();
        return this;
    }
    public String toString() {
        if (value == null) return emptyValue != null ? emptyValue : prefix + suffix;
        return prefix + value.toString() + suffix;
    }
    public StringJoiner add(CharSequence newElement) {
        if (value == null) value = new StringBuilder();
        else value.append(delimiter);
        value.append(newElement == null ? "null" : newElement.toString());
        return this;
    }
    public StringJoiner merge(StringJoiner other) {
        if (other == null) Fail.nothing(null);
        if (other.value != null) {
            String more = other.value.toString();
            if (value == null) value = new StringBuilder();
            else value.append(delimiter);
            value.append(more);
        }
        return this;
    }
    public int length() {
        if (value == null) return emptyValue != null ? emptyValue.length() : prefix.length() + suffix.length();
        return prefix.length() + value.length() + suffix.length();
    }
}
