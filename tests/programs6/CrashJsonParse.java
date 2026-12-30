import java.util.ArrayList;
import java.util.List;

public class CrashJsonParse {
    sealed interface Json permits JNull, JBool, JNum, JStr, JArr, JObj {
    }

    record JNull() implements Json {
    }

    record JBool(boolean value) implements Json {
    }

    record JNum(int value) implements Json {
    }

    record JStr(String value) implements Json {
    }

    record JArr(List<Json> items) implements Json {
    }

    record JObj(List<Entry> entries) implements Json {
    }

    record Entry(String key, Json value) {
    }

    static class JsonSyntaxException extends RuntimeException {
        JsonSyntaxException(String message, int position) {
            super(message + " at " + position);
        }
    }

    static class Parser {
        private final String text;
        private int pos;

        Parser(String text) {
            this.text = text;
        }

        Json parse() {
            Json value = parseValue();
            skipWhitespace();
            if (pos != text.length()) {
                throw new JsonSyntaxException("trailing data", pos);
            }
            return value;
        }

        private void skipWhitespace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private char peek() {
            skipWhitespace();
            if (pos >= text.length()) {
                throw new JsonSyntaxException("unexpected end", pos);
            }
            return text.charAt(pos);
        }

        private void expect(char ch) {
            if (peek() != ch) {
                throw new JsonSyntaxException("expected '" + ch + "'", pos);
            }
            pos++;
        }

        Json parseValue() {
            char ch = peek();
            return switch (ch) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> new JStr(parseString());
                case 't' -> {
                    parseWord("true");
                    yield new JBool(true);
                }
                case 'f' -> {
                    parseWord("false");
                    yield new JBool(false);
                }
                case 'n' -> {
                    parseWord("null");
                    yield new JNull();
                }
                default -> {
                    if (ch == '-' || Character.isDigit(ch)) {
                        yield parseNumber();
                    }
                    throw new JsonSyntaxException("bad value start '" + ch + "'", pos);
                }
            };
        }

        private void parseWord(String word) {
            if (!text.startsWith(word, pos)) {
                throw new JsonSyntaxException("expected " + word, pos);
            }
            pos += word.length();
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < text.length()) {
                char ch = text.charAt(pos++);
                if (ch == '"') {
                    return sb.toString();
                }
                if (ch == '\\') {
                    if (pos >= text.length()) {
                        throw new JsonSyntaxException("bad escape", pos);
                    }
                    char next = text.charAt(pos++);
                    sb.append(switch (next) {
                        case 'n' -> '\n';
                        case 't' -> '\t';
                        case '"' -> '"';
                        case '\\' -> '\\';
                        default -> throw new JsonSyntaxException("unknown escape", pos);
                    });
                } else {
                    sb.append(ch);
                }
            }
            throw new JsonSyntaxException("unclosed string", pos);
        }

        private JNum parseNumber() {
            int start = pos;
            if (pos < text.length() && text.charAt(pos) == '-') {
                pos++;
            }
            if (pos >= text.length() || !Character.isDigit(text.charAt(pos))) {
                throw new JsonSyntaxException("bad number", pos);
            }
            while (pos < text.length() && Character.isDigit(text.charAt(pos))) {
                pos++;
            }
            return new JNum(Integer.parseInt(text.substring(start, pos)));
        }

        private JArr parseArray() {
            expect('[');
            List<Json> items = new ArrayList<>();
            if (peek() == ']') {
                pos++;
                return new JArr(items);
            }
            while (true) {
                items.add(parseValue());
                char ch = peek();
                if (ch == ',') {
                    pos++;
                } else if (ch == ']') {
                    pos++;
                    return new JArr(items);
                } else {
                    throw new JsonSyntaxException("expected ',' or ']'", pos);
                }
            }
        }

        private JObj parseObject() {
            expect('{');
            List<Entry> entries = new ArrayList<>();
            if (peek() == '}') {
                pos++;
                return new JObj(entries);
            }
            while (true) {
                String key = parseString();
                if (peek() != ':') {
                    throw new JsonSyntaxException("expected ':' after key " + key, pos);
                }
                pos++;
                Json value = parseValue();
                entries.add(new Entry(key, value));
                char ch = peek();
                if (ch == ',') {
                    pos++;
                } else if (ch == '}') {
                    pos++;
                    return new JObj(entries);
                } else {
                    throw new JsonSyntaxException("expected ',' or '}'", pos);
                }
            }
        }
    }

    static String compact(Json json) {
        return switch (json) {
            case JNull n -> "null";
            case JBool(var value) -> Boolean.toString(value);
            case JNum(var value) -> Integer.toString(value);
            case JStr(var value) -> "\"" + value + "\"";
            case JArr(var items) -> {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < items.size(); i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append(compact(items.get(i)));
                }
                yield sb.append(']').toString();
            }
            case JObj(var entries) -> {
                StringBuilder sb = new StringBuilder("{");
                for (int i = 0; i < entries.size(); i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append('"').append(entries.get(i).key()).append("\":");
                    sb.append(compact(entries.get(i).value()));
                }
                yield sb.append('}').toString();
            }
        };
    }

    public static void main(String[] args) {
        String good = """
                {"name": "harbor", "count": 3, "tags": ["a", "b"], "ok": true}""";
        String bad = """
                {"name": "harbor" "count": 4}""";
        Json first = new Parser(good).parse();
        System.out.println("parsed: " + compact(first));
        if (first instanceof JObj(var entries)) {
            System.out.println("fields: " + entries.size());
            for (Entry entry : entries) {
                System.out.println("  " + entry.key() + " = " + compact(entry.value()));
            }
        }
        System.out.println("now parsing the second document");
        Json second = new Parser(bad).parse();
        System.out.println("never printed: " + compact(second));
    }
}
