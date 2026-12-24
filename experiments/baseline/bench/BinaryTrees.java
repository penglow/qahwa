// Allocating and walking many small objects.
public class BinaryTrees {
    static class Tree {
        final Tree left;
        final Tree right;

        Tree(Tree left, Tree right) {
            this.left = left;
            this.right = right;
        }

        int count() {
            return left == null ? 1 : 1 + left.count() + right.count();
        }
    }

    static Tree build(int depth) {
        return depth == 0 ? new Tree(null, null) : new Tree(build(depth - 1), build(depth - 1));
    }

    public static void main(String[] args) {
        Tree kept = build(16);
        long check = 0;
        for (int i = 0; i < 250; i++) check += build(14).count() + i;
        System.out.println(check + kept.count());
    }
}
