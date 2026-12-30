// An abstract sealed class hierarchy with a sealed intermediate class.
sealed abstract class Node permits Leaf, Branch {
    abstract int total();
    abstract String shape();
    String tag() { return shape() + ":" + total(); }
}

final class Leaf extends Node {
    private final int value;
    Leaf(int value) { this.value = value; }
    int total() { return value; }
    String shape() { return "leaf"; }
}

sealed abstract class Branch extends Node permits Pair {
    final Node left;
    final Node right;
    Branch(Node left, Node right) {
        this.left = left;
        this.right = right;
    }
}

final class Pair extends Branch {
    Pair(Node left, Node right) { super(left, right); }
    int total() { return left.total() + right.total(); }
    String shape() { return "pair"; }
}

class AbstractSealed {
    static String inspect(Node node) {
        if (node instanceof Leaf leaf) return "single " + leaf.total();
        if (node instanceof Pair pair) return "both " + pair.left.total() + "+" + pair.right.total();
        if (node instanceof Branch branch) return "branch " + branch.left.shape() + " " + branch.right.shape();
        return "node " + node.tag();
    }

    static Node tree(int depth, int seed) {
        if (depth == 0) return new Leaf(seed);
        return new Pair(tree(depth - 1, seed + 1), tree(depth - 1, seed * 2));
    }

    public static void main(String[] args) {
        Node leaf = new Leaf(5);
        Node pair = new Pair(new Leaf(2), new Leaf(3));
        Node nested = tree(2, 1);
        Node[] all = { leaf, pair, nested, new Leaf(0) };
        for (Node node : all) {
            System.out.println(node.getClass().getSimpleName() + " " + node.tag() + " | " + inspect(node));
        }
        Branch branch = (Branch) pair;
        System.out.println("branch left=" + branch.left.total() + " right=" + branch.right.total());
        System.out.println("leaf is Branch=" + (leaf instanceof Branch));
        System.out.println("nested is Pair=" + (nested instanceof Pair));
        System.out.println("nested is Node=" + (nested instanceof Node));
    }
}
