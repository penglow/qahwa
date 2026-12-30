// Abstract methods of an enum and their implementations in constant bodies (JLS 8.9.2).
class AbstractConstants {
    enum Expr {
        NUM(4) {
            int value() {
                return arg;
            }
            String text() {
                return "" + arg;
            }
        },
        ADD(1) {
            int value() {
                return arg + 10;
            }
            String text() {
                return "one+" + arg;
            }
        },
        MUL(2) {
            int value() {
                return arg * 10;
            }
            String text() {
                return "two*" + arg;
            }
        };

        final int arg;
        Expr(int arg) {
            this.arg = arg;
        }
        abstract int value();
        abstract String text();
        String show() {
            return name() + ":" + text() + "=" + value();
        }
    }

    enum Animal {
        CAT {
            protected String sound() {
                return "meow";
            }
        },
        DOG {
            protected String sound() {
                return "woof";
            }
        };
        protected abstract String sound();
        String speak() {
            return name() + " says " + sound();
        }
    }

    interface Described {
        String describe();
        default String twice() {
            return describe() + "+" + describe();
        }
    }

    enum Token implements Described {
        WORD {
            public String describe() {
                return "word";
            }
        },
        NUMBER {
            public String describe() {
                return "number";
            }
        };
    }

    public static void main(String[] args) {
        for (Expr e : Expr.values()) {
            System.out.println(e.show() + " arg=" + e.arg + " class=" + e.getClass().getName());
        }
        for (Animal a : Animal.values()) {
            System.out.println(a.speak() + " ordinal=" + a.ordinal());
        }
        for (Token t : Token.values()) {
            System.out.println(t.name() + " " + t.describe() + " " + t.twice());
        }
        System.out.println("expr count " + Expr.values().length);
        System.out.println("cat value " + Expr.ADD.value() + " mul " + Expr.MUL.text());
        System.out.println("animal protected through method " + Animal.DOG.speak());
        Described d = Token.WORD;
        System.out.println("through interface " + d.describe());
        System.out.println("constant classes " + Expr.NUM.getClass().getSimpleName() + " "
                + Animal.CAT.getClass().getName());
    }
}
