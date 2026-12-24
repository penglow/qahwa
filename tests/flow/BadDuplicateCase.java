// JLS: 14.11.1-270-A
// Tests: Two case constants cannot have the same value.
class BadDuplicateCase {
    public static void main(String[] args) {
        switch (args.length) { case 1: break; case 1: break; }
    }
}
