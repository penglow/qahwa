import java.util.*;
class NothingLeft {
    public static void main(String[] args) {
        Queue<String> q = new LinkedList<>();
        System.out.println(q.poll());
        q.remove();
    }
}
