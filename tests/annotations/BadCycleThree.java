@interface P { int k(); Q[] a(); }
@interface Q { R b(); int c(); }
@interface R { P z(); Q y(); }
@interface S { P p(); }
class BadCycleThree {}