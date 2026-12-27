/** Lines of conditionals whose condition is no constant, but decided by its left side. */
class DecidedChoice { static boolean c; static int z = 5; static boolean b(boolean x) { return x; } static int i(int x) { return x; }
static void t(int k) { switch (k) {
case 0: { char v =
(char) ((!true && c) ? 1 : (char) (z / 0)); break; }
case 1: { char v =
(char) ((!true && c) ? 1 : z / 0); break; }
case 2: { int v =
!true && c ? 1 : z / 0; break; }
case 3: { int v =
c ? 1 : z / 0; break; }
case 4: { int v =
false ? 1 : z / 0; break; }
case 5: { int v
= !true && c ? 1 : z / 0; break; }
case 6: { int v =
!true ? 1 : z / 0; break; }
case 7: { int v =
!true && c ? 1 : i(z) / 0; break; }
case 8: { int v;
v =
!true && c ? 1 : z / 0; break; }
case 9: { int v =
!false || c ? z / 0 : 1; break; }
case 10: { int v =
z / 0; break; }
case 11: { int v =
c || !true && c ? 1 : z / 0; break; }
case 12: { i(
!true && c ? 1 : z / 0); break; }
case 13: { int v =
b(c) && false
? 1
: z / 0; break; }
case 14: { int v =
!true && b(c)
? 1
: z / 0; break; }
case 15: { int v =
b(c) || true
? z / 0
: 1; break; }
case 16: { int v =
!true && c
? 1
: z / 0; break; }
case 17: { int v = i(1)
+ (!true && c
? 1
: z / 0); break; }
case 18: { int v = i(1)
+ (b(c) && false
? 1
: z / 0); break; }
case 19: { int v = 
i(!true && c
? 1
: z / 0); break; }
case 20: { int v = 
(!true && c
? 1
: c ? 2 :
z / 0); break; }
case 21: { int v = 
c
? 1
: !true && c
? 2
: z / 0; break; }
case 22: { int v = 
!c
? !true && c
? 2
: z / 0
: 1; break; }
case 23: { int v = i(3); v +=
!true && c
? 2
: z / 0; break; }
case 24: { int v = 
i(!(!true && c) && !true
? 1
: z / 0); break; }
case 25: { int v = 
(true && c
? 1
: z / 0); break; }
case 26: { int v = 
((!true && c ? c : !false)
? z / 0
: 1); break; }
case 27: { int v = 
(!(c && !true)
? z / 0
: 1); break; }
} }
public static void main(String[] a) { for (int k = 0; k < 28; k++) try { t(k); } catch (ArithmeticException e) { System.out.println(k + " " + e.getStackTrace()[0]); } } }