import java.util.*;
import java.util.stream.*;

/** parallelStream, parallel/sequential/ordered settings and deterministic parallel results. */
class StreamParallel {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>(List.of(5, 1, 4, 2, 3));
        System.out.println("stream parallel " + list.stream().isParallel());
        System.out.println("parallelStream parallel " + list.parallelStream().isParallel());
        System.out.println("parallel call " + list.stream().parallel().isParallel());
        System.out.println("sequential call " + list.parallelStream().sequential().isParallel());
        System.out.println("parallel then sequential " + list.stream().parallel().sequential().isParallel());
        System.out.println("unordered keeps parallel " + list.parallelStream().unordered().isParallel());
        System.out.println("collect parallel " + list.parallelStream().sorted().collect(Collectors.toList()));
        System.out.println("parallel map toList " + list.parallelStream().map(x -> x * x).toList());
        System.out.println("parallel filter " + list.parallelStream().filter(x -> x % 2 == 1).sorted().toList());
        System.out.println("parallel skip limit " + list.parallelStream().skip(1).limit(3).toList());
        System.out.println("parallel count " + list.parallelStream().filter(x -> x > 2).count());
        System.out.println("parallel reduce " + list.parallelStream().reduce(0, (a, b) -> a + b));
        System.out.println("parallel reduce identity " + list.parallelStream().reduce(10, (a, b) -> a + b));
        System.out.println("parallel any " + list.parallelStream().anyMatch(x -> x == 4));
        System.out.println("parallel all " + list.parallelStream().allMatch(x -> x > 0));
        System.out.println("parallel none " + list.parallelStream().noneMatch(x -> x > 9));
        System.out.println("parallel findFirst " + list.parallelStream().filter(x -> x > 3).findFirst());
        System.out.println("parallel min " + list.parallelStream().min(Integer::compare));
        System.out.println("parallel max " + list.parallelStream().max(Integer::compare));
        System.out.print("parallel forEachOrdered ");
        list.parallelStream().forEachOrdered(x -> System.out.print(x + " "));
        System.out.println();
        System.out.println("parallel int sum " + IntStream.rangeClosed(1, 100).parallel().sum());
        System.out.println("parallel long count " + LongStream.range(0L, 20L).parallel().filter(x -> x % 3 == 0).count());
        System.out.println("parallel double avg " + DoubleStream.of(1.0, 2.0, 3.0, 4.0).parallel().average());
        System.out.println("parallel boxed " + IntStream.range(0, 5).parallel().boxed().collect(Collectors.toList()));
        List<Integer> closable = Collections.synchronizedList(new ArrayList<>());
        Runnable closeTask = () -> closable.add(1);
        Stream<Integer> ps = Stream.of(1, 2, 3).parallel().onClose(closeTask);
        System.out.println("parallel close " + ps.map(x -> x + 1).toList() + " before " + closable);
        ps.close();
        System.out.println("parallel closed " + closable);
        System.out.println("parallel flatMap " + Stream.of(1, 2, 3).parallel().flatMap(x -> Stream.of(x, -x)).collect(Collectors.toList()));
        System.out.println("parallel distinct sorted " + Stream.of(3, 1, 2, 1).parallel().distinct().sorted().toList());
    }
}
