// JLS 8.10.2: a record body cannot contain an instance initializer.
record BadInstanceInitializer(int x) {
    {
        System.out.println(x);
    }
}
