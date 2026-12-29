import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/** The deque, queue and stack methods of `ArrayDeque`. */
class ArrayDequeBasics {
    public static void main(String[] args) {
        ArrayDeque<String> d = new ArrayDeque<>();
        System.out.println(d.isEmpty() + " " + d.size() + " " + d);
        d.addFirst("a");
        d.addLast("d");
        System.out.println(d.add("b") + " " + d.offer("c") + " " + d);
        System.out.println(d.offerFirst("front") + " " + d.offerLast("back") + " " + d);
        System.out.println("peek " + d.peek() + " " + d.peekFirst() + " " + d.peekLast() + " " + d.element() + " " + d.getFirst() + " " + d.getLast());
        System.out.println("remove " + d.remove() + " " + d.poll() + " " + d.removeFirst() + " " + d.removeLast());
        System.out.println("after removes " + d + " size " + d.size());
        System.out.println("poll ends " + d.pollFirst() + " " + d.pollLast() + " " + d);
        d.add("x");
        d.add("y");
        d.push("z");
        System.out.println("pushed " + d);
        System.out.println("pop " + d.pop() + " " + d + " peek " + d.peek());
        System.out.println("contains " + d.contains("x") + " " + d.contains("missing") + " remove " + d.remove("x") + " " + d.remove("missing") + " " + d);

        Iterator<String> it = d.iterator();
        while (it.hasNext()) {
            String item = it.next();
            if (item.equals("y")) it.remove();
        }
        System.out.println("after iterator " + d);
        ArrayDeque<Integer> numbers = new ArrayDeque<>(List.of(1, 2, 3, 4, 5));
        Iterator<Integer> down = numbers.descendingIterator();
        StringBuilder sb = new StringBuilder();
        while (down.hasNext()) sb.append(down.next()).append(' ');
        System.out.println("descending " + sb);

        Object[] objects = numbers.toArray();
        Integer[] typed = numbers.toArray(new Integer[0]);
        Integer[] wide = numbers.toArray(new Integer[8]);
        Integer[] made = numbers.toArray(Integer[]::new);
        System.out.println(Arrays.toString(objects) + " " + Arrays.toString(typed) + " " + wide.length + " " + Arrays.toString(made));

        ArrayDeque<Integer> copy = new ArrayDeque<>(numbers);
        ArrayDeque<Integer> sized = new ArrayDeque<>(20);
        sized.addAll(numbers);
        System.out.println("copy " + copy + " sized " + sized);
        boolean stableHash = numbers.hashCode() == numbers.hashCode();
        System.out.println("equals self " + numbers.equals(numbers) + " copy " + numbers.equals(copy) + " stable hash " + stableHash);
        System.out.println("toString " + numbers + " size " + numbers.size());

        @SuppressWarnings("unchecked")
        ArrayDeque<Integer> clone = (ArrayDeque<Integer>) numbers.clone();
        clone.add(99);
        System.out.println("clone " + clone + " original " + numbers + " " + clone.size() + " " + numbers.size());
        System.out.println("first last " + numbers.getFirst() + " " + numbers.getLast() + " " + numbers.peekFirst() + " " + numbers.peekLast());

        ArrayDeque<String> loop = new ArrayDeque<>(List.of("one", "two", "three"));
        StringBuilder each = new StringBuilder();
        loop.forEach(word -> each.append(word).append(':').append(word.length()).append(' '));
        System.out.println(each);
        System.out.println("removeIf " + loop.removeIf(word -> word.length() == 3) + " " + loop);
        loop.clear();
        System.out.println("cleared " + loop + " " + loop.isEmpty() + " " + loop.size() + " " + loop.poll() + " " + loop.peek());

        ArrayDeque<String> same = new ArrayDeque<>();
        same.add("a");
        System.out.println(same.equals(new ArrayDeque<>(List.of("a"))) + " " + same.equals(new ArrayDeque<>(List.of("b"))) + " " + same.equals("a"));
        System.out.println("empty contains " + loop.contains("x") + " " + new ArrayDeque<String>().contains(null) + " " + new ArrayDeque<String>().remove(null));
        ArrayDeque<String> three = new ArrayDeque<>(List.of("a", "b", "c"));
        System.out.println("copy constructor order " + three + " " + three.remove() + " " + three);
    }
}
