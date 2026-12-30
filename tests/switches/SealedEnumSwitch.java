// Qualified enum constants and a class inside a sealed interface switch.
sealed interface Signal permits Light, Mode {
    String label();
}

enum Light implements Signal {
    ON, OFF;
    public String label() { return "light-" + this; }
}

final class Mode implements Signal {
    private final String name;
    Mode(String name) { this.name = name; }
    public String label() { return "mode-" + name; }
}

class SealedEnumSwitch {
    static String describe(Signal signal) {
        return switch (signal) {
            case Light.ON -> "on";
            case Light.OFF -> "off";
            case Mode m -> "mode:" + m.label();
        };
    }

    static int code(Signal signal) {
        switch (signal) {
            case Light.ON:
                return 1;
            case Light.OFF:
                return 0;
            case Mode m:
                return m.label().length();
        }
    }

    static String light(Light light) {
        return switch (light) {
            case Light.ON -> "yes";
            case Light.OFF -> "no";
        };
    }

    public static void main(String[] args) {
        Signal[] signals = { Light.ON, Light.OFF, new Mode("auto"), new Mode("eco") };
        for (Signal signal : signals) {
            System.out.println(signal.getClass().getSimpleName() + " " + signal.label() + " -> " + describe(signal) + " code=" + code(signal));
        }
        for (Light light : Light.values()) {
            System.out.println("light " + light + " " + light(light));
        }
        Signal signal = signals[2];
        Mode mode = (Mode) signal;
        System.out.println("cast " + mode.label());
        System.out.println("on is Mode=" + (signals[0] instanceof Mode));
        System.out.println("mode is Signal=" + (mode instanceof Signal));
    }
}
