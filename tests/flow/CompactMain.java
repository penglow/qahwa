// JLS: 7.3-125#1, 7.3-126#1, 12.1.4-110-B, 12.1.4-120-B#3
// Tests: A compact file runs an instance main with no parameters and has fields and methods.
int count = 2;
static int twice(int n) { return n * 2; }
int next() { return ++count; }
void main() {
    System.out.println(twice(next()));
    System.out.println(count);
}
