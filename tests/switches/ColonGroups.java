// Switch expressions and statements that use colon-labeled statement groups.
class ColonGroups {
    static String describe(Object value) {
        return switch (value) {
            case null:
                yield "null";
            case String s: {
                int length = s.length();
                if (length == 0) {
                    yield "empty";
                }
                yield "text:" + length;
            }
            case Integer i:
                int doubled = i * 2;
                yield "double:" + doubled;
            default:
                yield "other";
        };
    }

    static int score(int n) {
        int result;
        switch (n) {
            case 0:
                result = 10;
                break;
            case 1:
            case 2:
                result = 20 + n;
                break;
            default:
                result = 30;
        }
        return result;
    }

    static int lookup(int n) {
        return switch (n) {
            case 1, 2:
                yield 100 + n;
            case 3: {
                int base = 300;
                yield base + n;
            }
            default:
                yield -1;
        };
    }

    public static void main(String[] args) {
        Object[] values = { null, "", "abcd", 7, -2, true };
        for (Object value : values) {
            System.out.println(describe(value));
        }
        for (int n = 0; n < 5; n++) {
            System.out.println("score " + n + "=" + score(n) + " lookup=" + lookup(n));
        }
        int total = 0;
        for (int n = 0; n < 4; n++) {
            total += lookup(n);
        }
        System.out.println("total=" + total);
        System.out.println("describe sum=" + describe("xy").length() + describe(5).length());
    }
}
