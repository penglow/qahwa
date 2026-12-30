// Enum constructors and members that look unusual but are ordinary declarations.
class CtorChainsAndMembers {
    enum Chained {
        ONE(1),
        TWO(2),
        DEFAULTED;
        final int value;
        Chained() {
            this(-1);
            System.out.println("Chained() for " + getClass().getName());
        }
        Chained(int value) {
            this.value = value;
            System.out.println("Chained(int " + value + ") class=" + getClass().getName());
        }
    }

    enum Generic {
        TEXT("hello"),
        NUMBER(3);
        final String stored;
        <T> Generic(T value) {
            stored = value.getClass().getSimpleName() + ":" + value;
            System.out.println("generic constructor " + stored);
        }
        void Generic() {
            System.out.println("method named Generic called");
        }
    }

    enum Members {
        X;
        static int created;
        static final String LABEL = "label";
        int values = 5;
        String name = "field name";
        private Members() {
            note();
        }
        static void note() {
            created++;
        }
        static Members[] values(int count) {
            Members[] result = new Members[count];
            for (int i = 0; i < count; i++) {
                result[i] = X;
            }
            return result;
        }
        static Members valueOf(String text, int extra) {
            return X;
        }
        int sum() {
            return values + name.length();
        }
        static String info() {
            return LABEL + " created=" + created;
        }
    }

    enum EarlyReturn {
        X;
        final int value;
        EarlyReturn() {
            if (name().length() > 0) {
                value = 1;
                return;
            }
            value = 2;
        }
    }

    enum SameName {
        SameName,
        OTHER;
    }

    enum Empty { }

    public static void main(String[] args) {
        for (Chained c : Chained.values()) {
            System.out.println("chained " + c.name() + "=" + c.value);
        }
        for (Generic g : Generic.values()) {
            System.out.println("generic " + g.name() + " stored=" + g.stored);
            g.Generic();
        }
        System.out.println("members " + Members.values().length + " " + Members.values(3).length
                + " " + Members.valueOf("X") + " " + Members.valueOf("text", 2));
        System.out.println("fields " + Members.X.values + " '" + Members.X.name + "' sum=" + Members.X.sum());
        System.out.println("static " + Members.info());
        System.out.println("early " + EarlyReturn.X.value);
        System.out.println("same name " + SameName.SameName + " " + SameName.valueOf("OTHER"));
        System.out.println("empty " + Empty.values().length + " " + Empty.class.getEnumConstants().length);
        System.out.println("same name field " + (SameName.SameName.getClass() == SameName.class));
    }
}
