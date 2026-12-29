public class BadYieldWithComma { static int f(int x){ return switch(x){ case 1 -> { yield (new int[]{1,2}[0]); } default -> 0; }; } }
