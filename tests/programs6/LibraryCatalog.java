// needs EnumMap, EnumSet and class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class LibraryCatalog {
    enum Genre {
        FICTION("FIC", 21, 0.25),
        SCIENCE("SCI", 14, 0.40),
        HISTORY("HIS", 28, 0.20),
        POETRY("POE", 10, 0.15);

        final String code;
        final int loanDays;
        final double dailyFine;

        Genre(String code, int loanDays, double dailyFine) {
            this.code = code;
            this.loanDays = loanDays;
            this.dailyFine = dailyFine;
        }

        double fineFor(int daysOut) {
            return daysOut <= loanDays ? 0.0 : (daysOut - loanDays) * dailyFine;
        }

        boolean longLoan() {
            return loanDays >= 21;
        }

        String label() {
            return code + ":" + name().toLowerCase();
        }
    }

    record Book(String isbn, String title, Genre genre, int year) {
        Book {
            if (isbn == null || isbn.length() != 6) {
                throw new IllegalArgumentException("bad isbn " + isbn);
            }
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("empty title");
            }
            if (year < 1900) {
                throw new IllegalArgumentException("bad year " + year);
            }
        }
    }

    record Loan(Book book, String member, int daysOut) {
        Loan {
            if (daysOut < 0) {
                throw new IllegalArgumentException("negative days");
            }
            if (member == null || member.isBlank()) {
                throw new IllegalArgumentException("missing member");
            }
        }
    }

    sealed interface Notice permits Reminder, Overdue, Lost {
    }

    record Reminder(Book book, int daysLeft) implements Notice {
    }

    record Overdue(Loan loan, double fine) implements Notice {
    }

    record Lost(Loan loan, double replacement) implements Notice {
    }

    static Notice noticeFor(Loan loan) {
        Genre g = loan.book().genre();
        if (loan.daysOut() == 0) {
            return new Reminder(loan.book(), g.loanDays);
        }
        if (loan.daysOut() <= g.loanDays) {
            return new Reminder(loan.book(), g.loanDays - loan.daysOut());
        }
        double fine = g.fineFor(loan.daysOut());
        if (fine >= 5.0) {
            return new Lost(loan, 24.0);
        }
        return new Overdue(loan, fine);
    }

    static String describe(Notice notice) {
        return switch (notice) {
            case Reminder(var book, var daysLeft) when daysLeft <= 3 ->
                    "soon: " + book.title() + " (" + daysLeft + " day(s) left)";
            case Reminder(var book, var daysLeft) ->
                    "ok: " + book.title() + " (" + daysLeft + " day(s) left)";
            case Overdue(Loan(Book(var isbn, var title, var genre, var year), var member, var daysOut), var fine) ->
                    "overdue: " + title + " by " + member + " " + daysOut + "d, fine " + String.format("%.2f", fine);
            case Lost(var loan, var replacement) ->
                    "lost: " + loan.book().title() + " billed " + String.format("%.2f", replacement);
        };
    }

    public static void main(String[] args) {
        List<Book> catalog = new ArrayList<>(List.of(
                new Book("BK1001", "The Quiet Harbor", Genre.FICTION, 2018),
                new Book("BK1002", "Signals in Glass", Genre.SCIENCE, 2021),
                new Book("BK1003", "A Short Atlas", Genre.HISTORY, 2009),
                new Book("BK1004", "Small Songs", Genre.POETRY, 2015),
                new Book("BK1005", "Winter Ledger", Genre.FICTION, 2022),
                new Book("BK1006", "Fields and Currents", Genre.SCIENCE, 2012),
                new Book("BK1007", "The Long Canal", Genre.HISTORY, 2019),
                new Book("BK1008", "Night Verses", Genre.POETRY, 2020)));

        System.out.println("catalog types: " + Book.class.getSimpleName() + ", " + Loan.class.getSimpleName()
                + ", genre class " + Genre.class.getName());

        catalog.sort(Comparator.comparing(Book::genre).thenComparing(Book::year).thenComparing(Book::title));
        System.out.printf("%-8s %-22s %-8s %-5s %s%n", "isbn", "title", "genre", "year", "loan");
        for (Book b : catalog) {
            System.out.printf("%-8s %-22s %-8s %-5d %d days%n",
                    b.isbn(), b.title(), b.genre(), b.year(), b.genre().loanDays);
        }

        EnumMap<Genre, Long> counts = catalog.stream()
                .collect(Collectors.groupingBy(Book::genre,
                        () -> new EnumMap<>(Genre.class),
                        Collectors.counting()));
        EnumMap<Genre, List<String>> titles = catalog.stream()
                .collect(Collectors.groupingBy(Book::genre,
                        () -> new EnumMap<>(Genre.class),
                        Collectors.mapping(Book::title, Collectors.toList())));
        EnumSet<Genre> featured = EnumSet.of(Genre.FICTION, Genre.POETRY);
        System.out.println("featured shelves: " + featured);
        System.out.println("other shelves: " + EnumSet.complementOf(featured));
        for (Genre g : Genre.values()) {
            System.out.printf("%-8s %-10s count=%d longLoan=%s fine/3d=%.2f%n",
                    g, g.label(), counts.getOrDefault(g, 0L), g.longLoan(), g.fineFor(g.loanDays + 3));
        }
        System.out.println("titles by genre: " + titles);

        List<Loan> loans = List.of(
                new Loan(catalog.get(0), "mira", 0),
                new Loan(catalog.get(1), "tavi", 17),
                new Loan(catalog.get(2), "jules", 30),
                new Loan(catalog.get(5), "mira", 40),
                new Loan(catalog.get(3), "noor", 12),
                new Loan(catalog.get(7), "tavi", 10));
        System.out.println();
        double totalFines = 0.0;
        for (Loan loan : loans) {
            Notice notice = noticeFor(loan);
            System.out.println("  " + loan.member() + " #" + loan.book().isbn() + " -> " + describe(notice));
            if (notice instanceof Overdue(_, var fine)) {
                totalFines += fine;
            }
        }
        System.out.printf("total overdue fines: %.2f%n", totalFines);

        Map<String, Long> byMember = loans.stream()
                .collect(Collectors.groupingBy(Loan::member, Collectors.counting()));
        Optional<Map.Entry<String, Long>> top = byMember.entrySet().stream()
                .max(Map.Entry.comparingByValue());
        System.out.println("member counts: " + byMember);
        System.out.println("top borrower: " + top.map(e -> e.getKey() + "=" + e.getValue()).orElse("none"));
        System.out.println("valueOf compare: " + Genre.valueOf("HISTORY").compareTo(Genre.SCIENCE));
        System.out.println("is EnumMap key class: " + Genre.class.getSimpleName() + " " + (Genre.SCIENCE.ordinal() == 1));
        try {
            catalog.add(new Book("SHORT", "Broken", Genre.FICTION, 2020));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected book: " + e.getMessage());
        }
    }
}
