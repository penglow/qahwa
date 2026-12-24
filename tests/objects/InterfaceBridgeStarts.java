// An interface whose method gives a more special type than the one above gets a default method from
// javac, and so its fields start together with a class that implements it.
class InterfaceBridgeStarts {
    static int note(String s) {
        System.out.println("start " + s);
        return 1;
    }

    interface Top {
        int A = note("Top");
        Object make();
    }

    interface Special extends Top {
        int B = note("Special");
        String make();
    }

    interface Same extends Top {
        int C = note("Same");
        Object make();
    }

    static class One implements Special, Same {
        public String make() {
            return "made";
        }
    }

    public static void main(String[] args) {
        Top t = new One();
        System.out.println(t.make());
        System.out.println(Same.C + Top.A);
    }
}
