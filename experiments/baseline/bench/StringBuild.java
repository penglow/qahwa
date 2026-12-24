// StringBuilder and the + operator on strings, then reading characters back.
public class StringBuild {
    public static void main(String[] args) {
        long check = 0;
        for (int round = 0; round < 60; round++) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 6000; i++) {
                text.append("item ").append(i).append(':').append(i * round).append(i % 2 == 0).append('\n');
            }
            String all = text.toString();
            for (int i = 0; i < all.length(); i++) check = check * 31 + all.charAt(i);
        }
        String grown = "";
        for (int i = 0; i < 1500; i++) grown = grown + i + ",";
        check = check * 31 + grown.length() + grown.hashCode();
        System.out.println(check);
    }
}
