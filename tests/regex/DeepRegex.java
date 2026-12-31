import java.util.regex.*;
class DeepRegex {
    public static void main(String[] args) {
        for (String open : new String[]{"(", "["}) {
            try {
                Pattern.compile(open.repeat(20000) + "a" + (open.equals("(") ? ")" : "]").repeat(20000));
                System.out.println("compiled");
            } catch (PatternSyntaxException e) {
                System.out.println(e.getDescription());
            }
        }
    }
}
