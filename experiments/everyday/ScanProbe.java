import java.io.*;
import java.util.*;
class ScanProbe {
    static void run(String name, String in, java.util.function.Consumer<Scanner> c) {
        System.out.print(name + ": ");
        Scanner s = new Scanner(in);
        try { c.accept(s); } catch (Throwable t) { System.out.print(" !" + t); }
        try { s.useDelimiter("\\A"); System.out.print("  rest " + (s.hasNext() ? "[" + s.next().replace("\n", "\\n").replace("\r", "\\r") + "]" : "none")); } catch (Throwable t) { System.out.print(" rest!" + t); }
        System.out.println();
    }
    static void p(Object o) { System.out.print("<" + String.valueOf(o).replace("\n", "\\n") + "> "); }
    public static void main(String[] a) {
        for (String n : new String[] {"5", "-5", "+5", "007", "1,234", "12,34", "1,2345", "2147483648", "-2147483648", "99999999999999999999", "1.5", "1e5", "-1.5E-3", ".5", "5.", "NaN", "Infinity", "-Infinity", "0x10", "abc", "5a", "1,234.5", "(5)", "5-", "--5", "\u0665", "1.5f", "1_000", "+1.5", "1e", "1e400", "true", "TRUE", "yes", "-", "+", ",123", "1,,234", "1234,567", "0,123", "-0", "-0.0", "1.2.3", "10%", "1E+5"}) {
            for (int k = 0; k < 4; k++) {
                int w = k;
                run(n + " " + "int long double boolean".split(" ")[k], n + " z", s -> { p(w == 0 ? s.hasNextInt() : w == 1 ? s.hasNextLong() : w == 2 ? s.hasNextDouble() : s.hasNextBoolean()); p(w == 0 ? (Object) s.nextInt() : w == 1 ? (Object) s.nextLong() : w == 2 ? (Object) s.nextDouble() : (Object) s.nextBoolean()); });
            }
        }
        run("nextInt nextLine", "5\nhello world\nx", s -> { p(s.nextInt()); p(s.nextLine()); p(s.nextLine()); });
        run("next", "  a b\n\n c ", s -> { p(s.next()); p(s.next()); p(s.next()); p(s.hasNext()); p(s.next()); });
        run("nextLine end", "a\nb", s -> { p(s.nextLine()); p(s.hasNextLine()); p(s.nextLine()); p(s.hasNextLine()); p(s.nextLine()); });
        run("nextLine end nl", "a\n", s -> { p(s.nextLine()); p(s.hasNextLine()); p(s.nextLine()); });
        run("nextLine crlf", "a\r\nb\rc\u2028d\u0085e\n\nf", s -> { while (s.hasNextLine()) p(s.nextLine()); });
        run("empty", "", s -> { p(s.hasNextLine()); p(s.hasNext()); p(s.hasNextInt()); p(s.nextInt()); });
        run("bad then next", "abc 5", s -> { try { s.nextInt(); } catch (InputMismatchException e) { p(e); p(e.getMessage()); } p(s.next()); p(s.nextInt()); });
        run("spaces only", "  \n ", s -> { p(s.hasNext()); p(s.hasNextLine()); p(s.nextLine()); p(s.nextLine()); });
        run("delim ,", "a,b,,c", s -> { s.useDelimiter(","); while (s.hasNext()) p(s.next()); });
        run("delim comma ws", "1, 2 ,3", s -> { s.useDelimiter("\\s*,\\s*"); while (s.hasNextInt()) p(s.nextInt()); });
        run("closed", "a b", s -> { s.close(); s.close(); s.next(); });
        run("radix", "ff 10", s -> { p(s.nextInt(16)); p(s.nextInt(2)); });
        run("byte short", "300 5", s -> { p(s.hasNextByte()); p(s.hasNextShort()); p(s.nextShort()); p(s.nextByte()); });
        run("float", "1.1 2", s -> { p(s.nextFloat()); p(s.nextFloat()); });
        run("nextLine then int", "x\n 7 y", s -> { p(s.nextLine()); p(s.nextInt()); p(s.nextLine()); });
        run("unicode ws", "a\u00a0b\u2003c\u001fd", s -> { while (s.hasNext()) p(s.next()); });
        run("skip", "abc", s -> { s.skip("ab"); p(s.next()); });
        run("mismatch end", "", s -> s.nextLine());
        run("big", "123456789012345678901234567890", s -> { p(s.nextBigInteger()); });
        run("hasNext int then line", "12 34\n56", s -> { p(s.hasNextInt()); p(s.nextLine()); p(s.nextInt()); });
        run("long mismatch msg", "99999999999", s -> s.nextInt());
        run("dbl mismatch msg", "x1", s -> s.nextDouble());
        run("bool msg", "x1", s -> s.nextBoolean());
        run("int hasNextLine int", "\n\n5\n", s -> { p(s.hasNextLine()); p(s.nextInt()); p(s.hasNextLine()); p(s.nextLine()); p(s.hasNextLine()); });
        run("toString", "", s -> p(s.toString().substring(0, 30)));
        run("null", "a", s -> new Scanner((String) null));
        run("null in", "a", s -> new Scanner((InputStream) null));
        try {
            var r = new BufferedReader(new InputStreamReader(new ByteArrayInputStream("a\r\nb\n\nc\rd".getBytes())));
            for (String l; (l = r.readLine()) != null; ) p(l);
            p(r.read()); p(r.ready()); r.close(); try { r.readLine(); } catch (IOException e) { p(e); }
            r = new BufferedReader(new StringReader("x\ny\n")); p(r.lines().toList()); p(r.lines().toList());
            r = new BufferedReader(new StringReader("x\r\ny")); p(r.read()); p(r.read()); p(r.read()); p(r.readLine());
        } catch (Exception e) { p(e); }
        System.out.println();
    }
}
