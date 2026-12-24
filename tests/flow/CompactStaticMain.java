// JLS: 7.3-125#1, 12.1.4-110-A, 12.1.4-120-A#2
// Tests: A compact file may declare a static main with args after its helpers.
static int f(int n) { return n == 0 ? 1 : n * f(n - 1); }
static void main(String[] args) {
    System.out.println(args.length);
    System.out.println(f(5));
}
