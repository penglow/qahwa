class SwitchMixedContext {
    public static void main(String[] a) {
        int k = a.length;
        System.out.println((double) switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        });
        System.out.println(0.0 + switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        });
        double d = 1.0;
        d += switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        };
        System.out.println(d);
        System.out.println(switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        } == 16777217.0);
        System.out.println((long) switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        });
        boolean c = k == 0;
        double e = c ? switch (k) {
            case 0 -> 16777217;
            default -> 2;
        } : 1.0f;
        System.out.println(e);
        float f = switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        };
        System.out.println(f);
        System.out.println(0.0 + (switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        }));
        System.out.println((long) (switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        }));
        double g = c ? (switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        }) : 1.0f;
        System.out.println(g);
        double h = (c ? switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        } : 1.0f);
        System.out.println(h);
        d = 1.0;
        d += (switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        });
        System.out.println(d);
        System.out.println((switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        }) == 16777217.0);
    }
}
