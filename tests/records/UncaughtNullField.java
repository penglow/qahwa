// The helpful NullPointerException message inside a record method that reads this.name.length()
// (JLS 8.10.3).
class UncaughtNullField {
    record Person(String name, String role) {
        int nameLength() {
            return this.name.length();
        }

        int roleLength() {
            return role.length();
        }

        String display() {
            return name + " (" + role + ")";
        }

        Person renamed(String other) {
            return new Person(other, role);
        }
    }

    static Person create(String name, String role) {
        return new Person(name, role);
    }

    public static void main(String[] args) {
        Person a = create("alpha", "engineer");
        Person b = create("beta", "teacher");
        System.out.println(a);
        System.out.println(b);
        System.out.println(a.nameLength() + b.nameLength());
        System.out.println(a.roleLength() + b.roleLength());
        System.out.println(a.display());
        System.out.println(b.renamed("gamma"));
        System.out.println(a.equals(create("alpha", "engineer")));
        System.out.println(a.equals(b));
        Person nullRole = create("delta", null);
        System.out.println(nullRole.display());
        Person nullName = create(null, "artist");
        System.out.println(nullName.display());
        System.out.println("about to read the name of the unnamed person");
        System.out.println(nullName.nameLength());
        System.out.println("not reached");
    }
}
