// Constructors with any number of arguments, called by hand and without writing it.
class VarargsSuper {
    public static void main(String[] args) {
        new Silent();
        new Written();
        new Two();
        new Plain();
        new Numbers();
        System.out.println(new Objects().count);
    }
}

class Ints {
    Ints(int... x) {
        System.out.println(x.length);
    }
}

class Silent extends Ints {
}

class Written extends Ints {
    Written() {
        super();
    }
}

class Two extends Ints {
    Two() {
        super(1, 2);
    }
}

class Nothing {
    Nothing(long... x) {
    }
}

class Plain extends Nothing {
    Plain() {
        super();
    }
}

class Numbers extends Nothing {
    Numbers() {
        super(1, 2, 3);
    }
}

class Many {
    int count;

    Many(Object... x) {
        System.out.println(x.getClass().getName());
        count = x.length;
    }
}

class Objects extends Many {
}
