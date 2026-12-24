// The method that javac adds is in the first class that has both the method and the interface.
class InheritedBridge {
    interface Source {
        Object get(int depth);
    }

    static class Base {
        public String get(int depth) {
            return depth == 0 ? null : "at " + 1 / (depth - 1);
        }
    }

    static
    class Joined extends Base implements Source {
        Joined self(int a) {
            return this;
        }
    }

    static class Deep extends Joined {
        Deep self(int a) {
            return a > 1 ? this : (new Deep[0])[0];
        }
    }

    static String all(Source s, Joined j, int depth) {
        return s.get(depth) + " " + j.self(depth) .get(depth);
    }

    public static void main(String[] args) {
        System.out.println(all(new Joined(), new Joined(), 2));
        System.out.println(all(new Deep(), new Deep(), 2));
        Joined j = args.length > 5 ? new Joined() : new Deep();
        if (args.length == 0) {
            ((Source) j).get(1);
        }
        System.out.println(all(j, j, 1));
    }
}
