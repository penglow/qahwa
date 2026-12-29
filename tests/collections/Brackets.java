import java.util.Stack;

/** Bracket matching with a `Stack` of opening characters. */
class Brackets {
    static boolean matches(char open, char close) {
        return (open == '(' && close == ')') || (open == '[' && close == ']') || (open == '{' && close == '}');
    }

    static void check(String text) {
        Stack<Character> stack = new Stack<>();
        int bad = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(' || c == '[' || c == '{') {
                stack.push(c);
            } else if (c == ')' || c == ']' || c == '}') {
                if (stack.empty() || !matches(stack.peek(), c)) {
                    bad = i;
                    break;
                }
                stack.pop();
            }
        }
        if (bad >= 0) {
            System.out.println(text + " bad at " + bad + " char " + text.charAt(bad) + " stack " + stack);
        } else if (!stack.empty()) {
            System.out.println(text + " unclosed " + stack + " top " + stack.peek() + " size " + stack.size());
        } else {
            System.out.println(text + " ok search ( " + stack.search('(') + " empty " + stack.empty());
        }
    }

    public static void main(String[] args) {
        check("(a + b) * [c - d]");
        check("{[()]}");
        check("([)]");
        check("((hello)");
        check("no brackets here");
        check("]");
        check("");
        check("a(b[c]{d}e)f");

        Stack<String> open = new Stack<>();
        open.push("(");
        open.push("[");
        open.push("{");
        System.out.println("open " + open);
        while (!open.empty()) {
            String top = open.pop();
            System.out.println("closed " + top + " left " + open + " more? " + !open.empty());
        }
        System.out.println("search after empty " + open.search("{"));
        try {
            open.pop();
        } catch (RuntimeException ex) {
            System.out.println("pop empty " + ex.getClass().getSimpleName());
        }
    }
}
