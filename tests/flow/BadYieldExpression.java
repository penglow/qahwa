class BadYieldExpression {
    int yield(int x) { return x; }
    int x = yield(1);
}
