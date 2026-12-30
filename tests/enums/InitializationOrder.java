// The order of initialization of an enum (JLS 8.9.2 and 12.4.2).
class InitializationOrder {
    static int step(String name, int value) {
        System.out.println(name);
        return value;
    }

    enum Order {
        FIRST(step("arg FIRST", 1)) {
            int bodyField = step("FIRST body field", 10);
            {
                System.out.println("FIRST body block");
            }
        },
        SECOND(step("arg SECOND", 2)) {
            int bodyField = step("SECOND body field", 20);
            {
                System.out.println("SECOND body block");
            }
        };

        final int arg;
        int field1 = step("Order field1", 100);
        static int static1 = step("Order static1", 1000);
        static {
            System.out.println("Order static block");
        }
        static int static2 = step("Order static2", 2000);
        {
            System.out.println("Order instance block");
        }
        int field2 = step("Order field2", 200);

        Order(int arg) {
            this.arg = arg;
            System.out.println("Order constructor class=" + getClass().getName() + " arg=" + arg);
        }
    }

    enum Chain {
        ONE(1),
        TWO(2);
        final int value;
        Chain() {
            this(-1);
            System.out.println("Chain() done");
        }
        Chain(int value) {
            this.value = value;
            System.out.println("Chain(int) value=" + value + " class=" + getClass().getName());
        }
    }

    public static void main(String[] args) {
        System.out.println("main starts");
        System.out.println("values length=" + Order.values().length);
        for (Order o : Order.values()) {
            System.out.println("value " + o.name() + " arg=" + o.arg + " fields=" + o.field1 + "," + o.field2);
        }
        System.out.println("statics " + Order.static1 + " " + Order.static2);
        System.out.println("--- Chain");
        for (Chain c : Chain.values()) {
            System.out.println("chain " + c.name() + "=" + c.value);
        }
        System.out.println("--- second look");
        System.out.println(Order.FIRST + " " + Chain.TWO.value);
    }
}
