import java.util.*;

/** `LinkedList` as a list, a queue and a stack. */
class LinkedLists {
    public static void main(String[] args) {
        LinkedList<String> l = new LinkedList<>();
        l.add("b"); l.addFirst("a"); l.addLast("c"); l.add(1, "x"); l.offer("d"); l.push("top"); l.offerFirst("ff"); l.offerLast("zz");
        System.out.println(l + " " + l.size());
        System.out.println(l.peek() + l.peekFirst() + l.peekLast() + l.element() + l.getFirst() + l.getLast() + l.get(3));
        System.out.println(l.poll() + l.pop() + l.pollLast() + l.remove() + l.removeFirst() + l.removeLast() + l.pollFirst() + " " + l);
        l.clear();
        System.out.println(l.peek() + " " + l.poll() + " " + l.pollLast() + " " + l.peekLast() + " " + l.isEmpty());
        for (String s : "a b c b a".split(" ")) l.add(s);
        System.out.println(l.removeFirstOccurrence("b") + " " + l.removeLastOccurrence("a") + " " + l.removeFirstOccurrence("q") + " " + l + " " + l.indexOf("b") + l.lastIndexOf("c") + l.contains("a"));
        l.set(1, "C");
        l.remove(0);
        l.remove("nothing");
        System.out.println(l);
        Queue<Integer> q = new LinkedList<>(List.of(3, 1, 2));
        int sum = 0;
        while (!q.isEmpty()) { int x = q.remove(); sum = sum * 10 + x; if (x == 3) q.add(9); }
        System.out.println(sum);
        Deque<Character> stack = new LinkedList<>();
        for (char c : "([])".toCharArray()) stack.push(c);
        while (stack.peek() != null) System.out.print(stack.pop());
        System.out.println();
        LinkedList<Integer> n = new LinkedList<>(Arrays.asList(5, 6, 7));
        for (Iterator<Integer> i = n.descendingIterator(); i.hasNext(); ) System.out.print(i.next() + " ");
        for (int x : n.reversed()) System.out.print(x + " ");
        System.out.println(n.equals(List.of(5, 6, 7)) + " " + n.hashCode());
        n.addAll(1, n);
        System.out.println(n + " " + n.toArray().length + " " + n.toArray(new Integer[0])[2]);
    }
}
