// Records and an enum with constant bodies as permitted subclasses of a sealed interface.
sealed interface Result permits Ok, Fail, Choice {
    String label();
}

record Ok(String note) implements Result {
    public String label() { return "ok:" + note; }
}

record Fail(int code) implements Result {
    public String label() { return "fail:" + code; }
}

enum Choice implements Result {
    YES {
        public String label() { return "yes"; }
    },
    NO {
        public String label() { return "no"; }
    };
    public String label() { return "unset"; }
}

class RecordsEnumsSealed {
    static String inspect(Result result) {
        if (result instanceof Ok ok) return "record ok " + ok.note().length();
        if (result instanceof Fail fail) return "record fail " + fail.code();
        if (result instanceof Choice choice) return "enum " + choice.ordinal() + " " + choice.label();
        return "result";
    }

    public static void main(String[] args) {
        Result[] all = { new Ok("done"), new Fail(404), Choice.YES, Choice.NO, new Ok("x") };
        for (Result result : all) {
            System.out.println(result.getClass().getSimpleName() + " " + result.label() + " | " + inspect(result));
        }
        Result result = all[0];
        Ok ok = (Ok) result;
        System.out.println("cast note=" + ok.note());
        System.out.println("ok is Fail=" + (result instanceof Fail));
        System.out.println("choice is Result=" + (all[2] instanceof Result));
        Object object = all[1];
        if (object instanceof Fail fail) {
            System.out.println("object fail code=" + fail.code());
        }
        int count = 0;
        for (Result r : all) {
            if (r.label().startsWith("ok")) count++;
        }
        System.out.println("ok count=" + count);
    }
}
