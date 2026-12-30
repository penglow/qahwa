// JLS 8.10.4.2: a compact constructor must not contain a return statement.
record BadCompactReturn(int x) {
    BadCompactReturn {
        if (x < 0) {
            return;
        }
    }
}
