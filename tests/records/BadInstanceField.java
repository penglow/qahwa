// JLS 8.10.2: a record body cannot declare a non-static field.
record BadInstanceField(int x) {
    int count = 0;
}
