// Valid corners of the enum syntax (JLS 8.9.1): empty bodies, commas, semicolons, annotations.
@interface Tag {
    String value();
    int count() default 1;
}

enum Empty { }

enum OnlySemicolon { ; }

enum OnlyComma { , }

enum TrailingComma {
    ONE,
    TWO,
    ;
}

enum ExtraSemicolons {
    X;
    ;
    int number = 3;
    ;
    int number() {
        return number;
    }
    ;
}

enum EmptyParens {
    P(),
    Q;
    final String text;
    EmptyParens() {
        text = name();
    }
}

enum BodyForms {
    FIRST { },
    SECOND {
        int value() {
            return 2;
        }
    },
    THIRD() {
        int value() {
            return 3;
        }
    };
    int value() {
        return 1;
    }
}

enum Annotated {
    @Tag("first") ONE,
    @Deprecated @Tag(value = "second", count = 2) TWO { },
    @SuppressWarnings("unused") THREE;
}

class SyntaxForms {
    enum SameName {
        SameName,
        OTHER;
    }

    public static void main(String[] args) {
        System.out.println("empty " + Empty.values().length + " " + Empty.class.getEnumConstants().length);
        System.out.println("semicolon " + OnlySemicolon.values().length);
        System.out.println("comma " + OnlyComma.values().length);
        System.out.println("trailing " + java.util.Arrays.toString(TrailingComma.values()));
        System.out.println("extra semis " + ExtraSemicolons.X.number + " " + ExtraSemicolons.X.number());
        for (EmptyParens e : EmptyParens.values()) {
            System.out.println("empty parens " + e.name() + " " + e.text + " " + e.ordinal());
        }
        for (BodyForms b : BodyForms.values()) {
            System.out.println("body " + b.name() + " value=" + b.value()
                    + " class=" + b.getClass().getName());
        }
        for (Annotated a : Annotated.values()) {
            System.out.println("annotated " + a.name() + " " + a.ordinal());
        }
        System.out.println("same name " + SameName.SameName + " " + SameName.OTHER
                + " " + SameName.values().length);
        System.out.println("declaring " + Annotated.TWO.getDeclaringClass().getName());
    }
}
