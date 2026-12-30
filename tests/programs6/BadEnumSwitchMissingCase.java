import java.util.ArrayList;
import java.util.List;

public class BadEnumSwitchMissingCase {
    enum Stage {
        DRAFT("draft", 1),
        REVIEW("review", 2),
        PUBLISHED("published", 3),
        ARCHIVED("archived", 4);

        final String label;
        final int order;

        Stage(String label, int order) {
            this.label = label;
            this.order = order;
        }

        boolean live() {
            return this == PUBLISHED;
        }

        String describe() {
            return label + " (" + order + ")";
        }
    }

    record Article(String title, Stage stage, int words) {
        Article {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("title required");
            }
            if (words < 0) {
                throw new IllegalArgumentException("words cannot be negative");
            }
        }

        String line() {
            return title + " [" + stage.label + "] " + words + "w";
        }
    }

    static int effort(Stage stage) {
        return switch (stage) {
            case DRAFT -> 1;
            case REVIEW -> 2;
            case PUBLISHED -> 3;
        };
    }

    static String summary(List<Article> articles) {
        StringBuilder sb = new StringBuilder();
        for (Article article : articles) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(article.line()).append(" effort=").append(effort(article.stage()));
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        List<Article> articles = new ArrayList<>(List.of(
                new Article("Harbor notes", Stage.DRAFT, 1200),
                new Article("Field guide", Stage.REVIEW, 3400),
                new Article("Winter ledger", Stage.PUBLISHED, 5200),
                new Article("Old atlas", Stage.ARCHIVED, 900)));
        System.out.println("stages: " + List.of(Stage.values()));
        for (Stage stage : Stage.values()) {
            System.out.println("  " + stage.describe() + " live=" + stage.live() + " effort=" + effort(stage));
        }
        System.out.println("summary: " + summary(articles));
        System.out.println("valueOf compare: " + Stage.valueOf("REVIEW").compareTo(Stage.DRAFT));
        System.out.println("orders: " + Stage.DRAFT.order + " " + Stage.REVIEW.order + " "
                + Stage.PUBLISHED.order + " " + Stage.ARCHIVED.order);
        try {
            new Article("", Stage.DRAFT, 10);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
    }
}
