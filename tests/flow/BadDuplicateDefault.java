// JLS: 14.11.1-270-C
// Tests: A switch block cannot have two default labels.
class BadDuplicateDefault {
    public static void main(String[] args) {
        switch (args.length) { default: break; default: break; }
    }
}
