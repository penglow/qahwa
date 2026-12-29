import java.util.Random;

// nextDouble, nextFloat, nextBoolean, nextGaussian, nextBytes and setSeed.
class RandomFloats {
    static String signed(byte[] data) {
        String s = "";
        for (int i = 0; i < data.length; i++) s += (i == 0 ? "" : " ") + data[i];
        return s;
    }

    public static void main(String[] args) {
        Random d = new Random(1);
        for (int i = 0; i < 6; i++) System.out.println("nextDouble() " + d.nextDouble());
        Random f = new Random(2);
        for (int i = 0; i < 6; i++) System.out.println("nextFloat() " + f.nextFloat());
        Random g = new Random(3);
        for (int i = 0; i < 6; i++) System.out.println("nextGaussian() " + g.nextGaussian());
        Random bo = new Random(4);
        String flags = "";
        for (int i = 0; i < 12; i++) flags += bo.nextBoolean() ? "T" : "F";
        System.out.println("nextBoolean() " + flags);
        Random by = new Random(5);
        for (int i = 0; i < 3; i++) {
            byte[] buf = new byte[8];
            by.nextBytes(buf);
            System.out.println("nextBytes() " + signed(buf));
        }
        Random seeded = new Random(6);
        double first = seeded.nextDouble();
        float second = seeded.nextFloat();
        seeded.setSeed(6);
        System.out.println("setSeed repeats: " + (first == seeded.nextDouble() && second == seeded.nextFloat()));

        Random range = new Random(8);
        boolean ok = true;
        for (int i = 0; i < 500; i++) {
            double x = range.nextDouble();
            float y = range.nextFloat();
            if (!(x >= 0.0 && x < 1.0) || !(y >= 0.0f && y < 1.0f)) ok = false;
        }
        System.out.println("ranges ok: " + ok);
    }
}
