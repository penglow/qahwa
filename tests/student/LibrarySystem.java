// Uses: classes, HashMap, ArrayList, interfaces, Comparable
import java.util.*;
public class LibrarySystem {
    static class Book implements Comparable<Book> {
        final String title, author;
        final int year;
        boolean out;
        Book(String t, String a, int y) { title = t; author = a; year = y; }
        @Override
        public int compareTo(Book o) {
            int c = author.compareTo(o.author);
            return c != 0 ? c : Integer.compare(year, o.year);
        }
        @Override
        public String toString() { return title + " (" + author + ", " + year + ")" + (out ? " *" : ""); }
    }
    public static void main(String[] args) {
        List<Book> books = new ArrayList<>();
        books.add(new Book("Sand", "Harb", 1998));
        books.add(new Book("Tide", "Aziz", 2004));
        books.add(new Book("Dune Road", "Harb", 1987));
        books.add(new Book("Palm", "Saleh", 2015));
        Map<String, Book> byTitle = new HashMap<>();
        for (Book b : books) byTitle.put(b.title, b);
        byTitle.get("Tide").out = true;
        Collections.sort(books);
        for (Book b : books) System.out.println(b);
        System.out.println(byTitle.keySet());
        System.out.println(Collections.min(books) + " / " + Collections.max(books));
    }
}
