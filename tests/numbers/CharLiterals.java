// JLS: 3.10.4-300#3
// Tests: char literals and escapes
public class CharLiterals {
    public static void main(String[] args) {
        System.out.println('a');
        System.out.println('\t');
        System.out.println((int) '\n');
        System.out.println((int) '\'');
        System.out.println((int) '\\');
        System.out.println((int) '\0');
        System.out.println((int) '\377');
        System.out.println((int) '\u0041');
        System.out.println((int) '\uffff');
        System.out.println((int) '\s');
        System.out.println('"');
    }
}
