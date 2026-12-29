import java.util.*;
import java.util.stream.*;

/** String.chars and String.lines with empty, single and multi-line text. */
class StringStreams {
    public static void main(String[] args) {
        System.out.println("chars empty " + "".chars().count() + " sum " + "".chars().sum());
        System.out.println("chars abc " + Arrays.toString("abc".chars().toArray()));
        System.out.println("chars boxed " + "abc".chars().boxed().toList());
        System.out.println("chars sum " + "abc".chars().sum() + " count " + "hello".chars().count());
        System.out.println("chars letters " + "hello".chars().mapToObj(c -> String.valueOf((char) c)).toList());
        System.out.println("chars filter " + "banana".chars().filter(c -> c == 'a').count());
        System.out.println("chars distinct sorted " + "banana".chars().distinct().sorted().boxed().toList());
        String built = "abc".chars().collect(StringBuilder::new, (sb, c) -> sb.append((char) c), StringBuilder::append).toString();
        System.out.println("chars collect " + built);
        System.out.println("chars limit skip " + "abcdef".chars().boxed().skip(2).limit(3).toList());
        System.out.println("chars map upper " + "abc".chars().map(c -> c - 32).collect(StringBuilder::new, (sb, c) -> sb.append((char) c), StringBuilder::append));

        System.out.println("lines empty count " + "".lines().count() + " list " + "".lines().toList());
        System.out.println("lines none " + "one".lines().count() + " " + "one".lines().toList());
        System.out.println("lines trailing " + "a\nb\n".lines().toList() + " count " + "a\nb\n".lines().count());
        System.out.println("lines crlf " + "a\r\nb\r\n".lines().toList());
        System.out.println("lines blank " + "a\n\nb".lines().toList());
        System.out.println("lines newline only " + "\n".lines().count() + " " + "\n".lines().toList());
        System.out.println("lines lengths " + "one\ntwo\nthree".lines().map(String::length).toList());
        System.out.println("lines filter " + "  a  \n\n  b\n c".lines().filter(s -> !s.isBlank()).map(String::trim).toList());
        System.out.println("lines joining " + "x\ny\nz".lines().collect(Collectors.joining("|")));
        System.out.println("lines skip limit " + "1\n2\n3\n4".lines().skip(1).limit(2).toList());
        Stream<String> lines = "first\nsecond".lines();
        System.out.println("lines map upper " + lines.map(String::toUpperCase).toList());
        System.out.println("lines empty stream " + "end".lines().filter(s -> s.equals("x")).count());
    }
}
