// A small machine whose instructions are an enum: a jump for each step.
public class EnumSwitch {
    enum Op { LOAD, ADD, SUB, MUL, SWAP, DUP, JUMP, DEC }

    static long run(Op[] code, int rounds) {
        long a = 1, b = 7;
        int left = rounds, at = 0;
        while (left > 0) {
            switch (code[at++]) {
                case LOAD -> a = left & 15;
                case ADD -> a += b;
                case SUB -> a -= b >> 1;
                case MUL -> a = a * 31 & 0xffffff;
                case SWAP -> { long t = a; a = b; b = t; }
                case DUP -> b = a;
                case JUMP -> at = 0;
                case DEC -> left--;
            }
        }
        return a ^ b;
    }

    public static void main(String[] args) {
        Op[] code = { Op.LOAD, Op.ADD, Op.MUL, Op.SWAP, Op.SUB, Op.DUP, Op.ADD, Op.DEC, Op.JUMP };
        System.out.println(run(code, 20_000_000));
    }
}
