/** JLS 14.20: try inside try, catch, finally, loops, switch and switch expressions. */
class NestedTry {
    static class Boom extends RuntimeException { Boom(String m) { super(m); } }

    static int deep(int x) {
        try {
            System.out.println("outer try " + x);
            try {
                System.out.println("inner try " + x);
                if (x == 1) throw new Boom("inner-one");
                if (x == 2) return 20;
            } catch (Boom e) {
                System.out.println("inner catch " + e.getMessage());
                throw new IllegalArgumentException("wrapped-" + x);
            } finally {
                System.out.println("inner finally " + x);
            }
            return 10;
        } catch (IllegalArgumentException e) {
            System.out.println("outer catch " + e.getMessage());
            try {
                if (x == 3) throw new IllegalStateException("catch-in-catch");
            } catch (IllegalStateException e2) {
                System.out.println("caught in catch " + e2.getMessage());
            } finally {
                System.out.println("finally in catch " + x);
            }
            return 30;
        } finally {
            System.out.println("outer finally " + x);
            try {
                if (x == 1) throw new Error("error-in-finally");
            } catch (Error e3) {
                System.out.println("caught in finally " + e3.getMessage());
            }
        }
    }

    static int oldSwitch(int k) {
        switch (k) {
            case 0:
                try {
                    System.out.println("old 0 try");
                    throw new Boom("old");
                } catch (Boom e) {
                    System.out.println("old 0 caught " + e.getMessage());
                } finally {
                    System.out.println("old 0 fin");
                }
                return 100;
            case 1:
                try {
                    System.out.println("old 1 try");
                    return 101;
                } finally {
                    System.out.println("old 1 fin");
                }
            default:
                try {
                    System.out.println("old default " + k);
                    break;
                } finally {
                    System.out.println("old default fin " + k);
                }
        }
        return -k;
    }

    static int arrowSwitch(int k) {
        switch (k) {
            case 0 -> {
                try {
                    System.out.println("arrow 0 try");
                    throw new Boom("arrow");
                } catch (Boom e) {
                    System.out.println("arrow 0 caught " + e.getMessage());
                } finally {
                    System.out.println("arrow 0 fin");
                }
            }
            case 1 -> {
                try {
                    System.out.println("arrow 1 try");
                } finally {
                    System.out.println("arrow 1 fin");
                }
            }
            default -> {
                try {
                    System.out.println("arrow default " + k);
                    if (k == 2) throw new Boom("arrow2");
                } catch (Boom e) {
                    System.out.println("arrow default caught " + e.getMessage());
                } finally {
                    System.out.println("arrow default fin " + k);
                }
            }
        }
        return k * 10;
    }

    static int exprSwitch(int k) {
        return switch (k) {
            case 0 -> {
                try {
                    System.out.println("expr 0");
                    if (k == 0) throw new Boom("z");
                    yield 1;
                } catch (Boom e) {
                    System.out.println("expr caught " + e.getMessage());
                    yield 11;
                } finally {
                    System.out.println("expr 0 fin");
                }
            }
            case 1 -> {
                try {
                    System.out.println("expr 1");
                    yield 22;
                } finally {
                    System.out.println("expr 1 fin");
                }
            }
            default -> {
                try {
                    System.out.println("expr default " + k);
                    throw new Boom("d" + k);
                } catch (Boom e) {
                    System.out.println("expr default caught " + e.getMessage());
                    yield 33;
                }
            }
        };
    }

    static int exprWithNestedSwitch(int k) {
        int r = 0;
        try {
            r = switch (k) {
                case 0 -> {
                    try {
                        yield 5;
                    } finally {
                        System.out.println("in switch expr arm finally 0");
                    }
                }
                default -> throw new Boom("arm-" + k);
            };
        } catch (Boom e) {
            System.out.println("caught after switch expr " + e.getMessage());
            r = -1;
        } finally {
            System.out.println("fin after switch expr " + k);
        }
        return r;
    }

    public static void main(String[] args) {
        System.out.println("deep 1 = " + deep(1));
        System.out.println("deep 2 = " + deep(2));
        System.out.println("deep 3 = " + deep(0));
        for (int k = 0; k < 3; k++) {
            try {
                System.out.println("loop " + k + " old " + oldSwitch(k));
                System.out.println("loop " + k + " arrow " + arrowSwitch(k));
                System.out.println("loop " + k + " expr " + exprSwitch(k));
                System.out.println("loop " + k + " nested " + exprWithNestedSwitch(k));
            } finally {
                System.out.println("loop fin " + k);
            }
        }
        try {
            for (int i = 0; i < 3; i++) {
                try {
                    if (i == 1) throw new Boom("loop" + i);
                    System.out.println("nested loop body " + i);
                } catch (Boom e) {
                    System.out.println("nested loop catch " + e.getMessage());
                    continue;
                } finally {
                    System.out.println("nested loop fin " + i);
                }
                System.out.println("nested loop after " + i);
            }
            throw new Boom("after-loop");
        } catch (Boom e) {
            System.out.println("final catch " + e.getMessage());
        }
        for (String s : new String[]{"a", "b", "c"}) {
            switch (s) {
                case "a":
                    try {
                        System.out.println("s a");
                    } finally {
                        System.out.println("s a fin");
                    }
                    break;
                case "b": {
                    try {
                        throw new Boom("s b");
                    } catch (Boom e) {
                        System.out.println("s b caught");
                    }
                    break;
                }
                default:
                    try {
                        System.out.println("s default " + s);
                    } catch (RuntimeException e) {
                        System.out.println("no");
                    }
            }
        }
    }
}
