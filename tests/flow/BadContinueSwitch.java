// JLS: 14.16-400
// Tests: A switch is not a continue target.
class BadContinueSwitch {
    public static void main(String[] args) {
        switch (args.length) { default -> { continue; } }
    }
}
