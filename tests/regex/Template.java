public class Template {
    public static void main(String[] args) {
        System.out.println("Hello ${name}!".replaceAll("\\$\\{name\\}", "Qahwa"));
        System.out.println("a-b-c".replaceAll("-", ":"));
    }
}
