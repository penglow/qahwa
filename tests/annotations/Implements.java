import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@interface Marker {
    String value();
}

class Implements implements Marker {
    public String value() {
        return "ok";
    }

    public Class<? extends Annotation> annotationType() {
        return null;
    }

    static void main(String[] args) {
        Marker m = new Marker() {
            public String value() {
                return "anon";
            }

            public Class<? extends Annotation> annotationType() {
                return null;
            }
        };
        System.out.println(new Implements().value() + " " + (m instanceof Annotation) + " " + m.value());
    }
}
