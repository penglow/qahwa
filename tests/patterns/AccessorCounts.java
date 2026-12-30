// How often accessors run when guards fail: rows of a switch share what they read. Written by a random program.
public class AccessorCounts {
static StringBuilder log = new StringBuilder();
static boolean no() { log.append("!"); return false; }
record I(int a, int b) {public int a() { log.append("a"); return a; } public int b() { log.append("b"); return b; }}
record M(int a, Object b) {public int a() { log.append("a"); return a; } public Object b() { log.append("b"); return b; }}
record N(Object a, int b) {public Object a() { log.append("a"); return a; } public int b() { log.append("b"); return b; }}
record L(Object a, Object b) {public Object a() { log.append("a"); return a; } public Object b() { log.append("b"); return b; }}
record T(int a, int b, int c) {public int a() { log.append("a"); return a; } public int b() { log.append("b"); return b; } public int c() { log.append("c"); return c; }}
record B(boolean a, long b) {public boolean a() { log.append("a"); return a; } public long b() { log.append("b"); return b; }}
record O(Object a, Object b, Object c) {public Object a() { log.append("a"); return a; } public Object b() { log.append("b"); return b; } public Object c() { log.append("c"); return c; }}
record J(int a) {public int a() { log.append("a"); return a; }}
record K(int a, Object b, int c) {public int a() { log.append("a"); return a; } public Object b() { log.append("b"); return b; } public int c() { log.append("c"); return c; }}
record P(Object a, int b, int c) {public Object a() { log.append("a"); return a; } public int b() { log.append("b"); return b; } public int c() { log.append("c"); return c; }}
record U(Object a, int b, Object c) {public Object a() { log.append("a"); return a; } public int b() { log.append("b"); return b; } public Object c() { log.append("c"); return c; }}
static int f0(Object o) { return switch (o) { case I(int v0, var v1) when no() -> 0; case I(int v2, _) when no() -> 1; case I(int v4, int v5) -> 2; default -> 9; }; }
static int f1(Object o) { return switch (o) { case K(_, var v1, int v2) when no() -> 0; case K(_, String v4, _) when no() -> 1; default -> 9; }; }
static int f2(Object o) { return switch (o) { case K(_, I(_, int v1), int v2) when no() -> 0; case K(_, Object v4, int v5) when no() -> 1; case K(int v6, I(_, int v7), var v8) when no() -> 2; default -> 9; }; }
static int f3(Object o) { return switch (o) { case O(Integer v0, Integer v1, Integer v2) when no() -> 0; case O(I(_, int v3), M(int v4, String v4w), String v5) when no() -> 1; case O(String v6, var v7, I(int v8, var v8w)) when no() -> 2; default -> 9; }; }
static int f4(Object o) { return switch (o) { case M(var v0, Integer v1) when no() -> 0; case M(int v2, I(_, int v3)) when no() -> 1; case M(_, I(int v5, var v5w)) when no() -> 2; case M(int v6, I(int v7, var v7w)) -> 3; default -> 9; }; }
static int f5(Object o) { return switch (o) { case J(var v0) when no() -> 0; case J(var v1) when no() -> 1; default -> 9; }; }
static int f6(Object o) { return switch (o) { case P(I(var v0, _), _, _) when no() -> 0; case P(I(int v3, var v3w), int v4, _) when no() -> 1; case P(Object v6, var v7, int v8) -> 2; default -> 9; }; }
static int f7(Object o) { return switch (o) { case U(Object v0, int v1, Integer v2) when no() -> 0; case U(String v3, _, I(int v5, var v5w)) when no() -> 1; case U(Object v6, _, I(_, int v8)) when no() -> 2; default -> 9; }; }
static int f8(Object o) { return switch (o) { case L(I(var v0, _), Integer v1) when no() -> 0; case L(I(int v2, var v2w), I(var v3, _)) -> 1; default -> 9; }; }
static int f9(Object o) { return switch (o) { case M(int v0, Object v1) when no() -> 0; case M(int v2, Integer v3) when no() -> 1; case M(var v4, var v5) -> 2; default -> 9; }; }
static int f10(Object o) { return switch (o) { case J(var v0) when no() -> 0; case J(_) -> 1; default -> 9; }; }
static int f11(Object o) { return switch (o) { case T(_, var v1, _) when no() -> 0; case T(_, int v4, int v5) when no() -> 1; case T(var v6, int v7, _) -> 2; default -> 9; }; }
static int f12(Object o) { return switch (o) { case J(var v0) when no() -> 0; case J(var v1) -> 1; default -> 9; }; }
static int f13(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(int v1) when no() -> 1; case J(int v2) -> 2; default -> 9; }; }
static int f14(Object o) { return switch (o) { case T(int v0, int v1, int v2) when no() -> 0; case T(int v3, _, _) when no() -> 1; case T(int v6, _, int v8) -> 2; default -> 9; }; }
static int f15(Object o) { return switch (o) { case T(_, var v1, _) when no() -> 0; case T(_, _, _) -> 1; default -> 9; }; }
static int f16(Object o) { return switch (o) { case K(int v0, M(int v1, String v1w), int v2) when no() -> 0; case K(_, I(var v4, _), var v5) when no() -> 1; case K(_, I(var v7, _), var v8) when no() -> 2; default -> 9; }; }
static int f17(Object o) { return switch (o) { case K(_, Integer v1, var v2) when no() -> 0; case K(_, I(_, int v4), _) when no() -> 1; case K(int v6, String v7, _) when no() -> 2; default -> 9; }; }
static int f18(Object o) { return switch (o) { case L(Integer v0, I(_, int v1)) when no() -> 0; case L(_, Integer v3) -> 1; default -> 9; }; }
static int f19(Object o) { return switch (o) { case K(int v0, _, _) when no() -> 0; case K(int v3, String v4, var v5) when no() -> 1; case K(_, _, var v8) when no() -> 2; case K(_, Integer v10, var v11) -> 3; default -> 9; }; }
static int f20(Object o) { return switch (o) { case L(String v0, I(var v1, _)) when no() -> 0; case L(I(_, int v2), Integer v3) when no() -> 1; case L(Integer v4, Integer v5) -> 2; default -> 9; }; }
static int f21(Object o) { return switch (o) { case B(boolean v0, long v1) when no() -> 0; case B(boolean v2, var v3) -> 1; default -> 9; }; }
static int f22(Object o) { return switch (o) { case J(_) when no() -> 0; case J(int v1) when no() -> 1; case J(var v2) when no() -> 2; default -> 9; }; }
static int f23(Object o) { return switch (o) { case J(var v0) when no() -> 0; case J(var v1) -> 1; default -> 9; }; }
static int f24(Object o) { return switch (o) { case I(var v0, var v1) when no() -> 0; case I(var v2, var v3) when no() -> 1; case I(int v4, _) -> 2; default -> 9; }; }
static int f25(Object o) { return switch (o) { case L(var v0, M(int v1, String v1w)) when no() -> 0; case L(I(int v2, var v2w), Object v3) -> 1; default -> 9; }; }
static int f26(Object o) { return switch (o) { case I(_, var v1) when no() -> 0; case I(var v2, _) when no() -> 1; case I(var v4, _) -> 2; default -> 9; }; }
static int f27(Object o) { return switch (o) { case T(var v0, var v1, _) when no() -> 0; case T(int v3, _, int v5) when no() -> 1; case T(var v6, int v7, _) when no() -> 2; default -> 9; }; }
static int f28(Object o) { return switch (o) { case L(I(_, int v0), I(int v1, var v1w)) when no() -> 0; case L(_, Object v3) -> 1; default -> 9; }; }
static int f29(Object o) { return switch (o) { case L(I(_, int v0), var v1) when no() -> 0; case L(String v2, _) when no() -> 1; case L(I(int v4, var v4w), String v5) -> 2; default -> 9; }; }
static int f30(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(int v1) when no() -> 1; case J(int v2) when no() -> 2; case J(var v3) -> 3; default -> 9; }; }
static int f31(Object o) { return switch (o) { case J(var v0) when no() -> 0; case J(var v1) when no() -> 1; case J(_) -> 2; default -> 9; }; }
static int f32(Object o) { return switch (o) { case U(Integer v0, int v1, Object v2) when no() -> 0; case U(I(var v3, _), var v4, String v5) when no() -> 1; case U(I(_, int v6), var v7, I(_, int v8)) when no() -> 2; default -> 9; }; }
static int f33(Object o) { return switch (o) { case U(String v0, _, I(_, int v2)) when no() -> 0; case U(I(var v3, _), var v4, var v5) when no() -> 1; case U(M(int v6, String v6w), var v7, I(_, int v8)) when no() -> 2; default -> 9; }; }
static int f34(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(_) -> 1; default -> 9; }; }
static int f35(Object o) { return switch (o) { case L(I(_, int v0), I(var v1, _)) when no() -> 0; case L(Integer v2, _) -> 1; default -> 9; }; }
static int f36(Object o) { return switch (o) { case T(var v0, _, var v2) when no() -> 0; case T(var v3, int v4, int v5) when no() -> 1; case T(_, int v7, var v8) when no() -> 2; case T(int v9, int v10, int v11) -> 3; default -> 9; }; }
static int f37(Object o) { return switch (o) { case T(_, var v1, var v2) when no() -> 0; case T(int v3, int v4, _) when no() -> 1; case T(int v6, var v7, _) -> 2; default -> 9; }; }
static int f38(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(_) when no() -> 1; case J(var v2) -> 2; default -> 9; }; }
static int f39(Object o) { return switch (o) { case I(_, var v1) when no() -> 0; case I(var v2, var v3) when no() -> 1; case I(_, int v5) -> 2; default -> 9; }; }
static int f40(Object o) { return switch (o) { case M(_, Integer v1) when no() -> 0; case M(_, M(int v3, String v3w)) when no() -> 1; case M(_, var v5) when no() -> 2; case M(var v6, var v7) -> 3; default -> 9; }; }
static int f41(Object o) { return switch (o) { case P(M(int v0, String v0w), var v1, _) when no() -> 0; case P(_, _, int v5) when no() -> 1; case P(var v6, int v7, _) -> 2; default -> 9; }; }
static int f42(Object o) { return switch (o) { case K(var v0, I(var v1, _), int v2) when no() -> 0; case K(int v3, I(var v4, _), _) when no() -> 1; default -> 9; }; }
static int f43(Object o) { return switch (o) { case B(var v0, long v1) when no() -> 0; case B(var v2, var v3) when no() -> 1; case B(boolean v4, var v5) -> 2; default -> 9; }; }
static int f44(Object o) { return switch (o) { case L(I(var v0, _), _) when no() -> 0; case L(var v2, Integer v3) -> 1; default -> 9; }; }
static int f45(Object o) { return switch (o) { case P(I(int v0, var v0w), int v1, int v2) when no() -> 0; case P(_, int v4, int v5) when no() -> 1; case P(Object v6, int v7, int v8) -> 2; default -> 9; }; }
static int f46(Object o) { return switch (o) { case P(Integer v0, int v1, var v2) when no() -> 0; case P(I(_, int v3), var v4, var v5) -> 1; default -> 9; }; }
static int f47(Object o) { return switch (o) { case O(Object v0, Object v1, I(_, int v2)) when no() -> 0; case O(var v3, M(int v4, String v4w), _) when no() -> 1; default -> 9; }; }
static int f48(Object o) { return switch (o) { case K(var v0, _, _) when no() -> 0; case K(_, Object v4, var v5) when no() -> 1; default -> 9; }; }
static int f49(Object o) { return switch (o) { case J(_) when no() -> 0; case J(var v1) when no() -> 1; case J(var v2) -> 2; default -> 9; }; }
static int f50(Object o) { return switch (o) { case U(_, _, String v2) when no() -> 0; case U(M(int v3, String v3w), int v4, Integer v5) -> 1; default -> 9; }; }
static int f51(Object o) { return switch (o) { case P(_, _, int v2) when no() -> 0; case P(I(var v3, _), int v4, var v5) -> 1; default -> 9; }; }
static int f52(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(var v1) when no() -> 1; case J(_) -> 2; default -> 9; }; }
static int f53(Object o) { return switch (o) { case T(var v0, _, _) when no() -> 0; case T(var v3, int v4, var v5) when no() -> 1; case T(var v6, _, _) -> 2; default -> 9; }; }
static int f54(Object o) { return switch (o) { case I(var v0, _) when no() -> 0; case I(var v2, _) -> 1; default -> 9; }; }
static int f55(Object o) { return switch (o) { case J(int v0) when no() -> 0; case J(_) when no() -> 1; case J(_) -> 2; default -> 9; }; }
static int f56(Object o) { return switch (o) { case U(I(var v0, _), _, M(int v2, String v2w)) when no() -> 0; case U(M(int v3, String v3w), int v4, String v5) when no() -> 1; case U(Integer v6, _, String v8) -> 2; default -> 9; }; }
static int f57(Object o) { return switch (o) { case T(var v0, int v1, int v2) when no() -> 0; case T(var v3, _, int v5) -> 1; default -> 9; }; }
static int f58(Object o) { return switch (o) { case U(Integer v0, int v1, M(int v2, String v2w)) when no() -> 0; case U(_, var v4, String v5) when no() -> 1; case U(_, var v7, Object v8) when no() -> 2; default -> 9; }; }
static int f59(Object o) { return switch (o) { case I(_, _) when no() -> 0; case I(int v2, var v3) when no() -> 1; case I(int v4, _) -> 2; default -> 9; }; }
static int f60(Object o) { return switch (o) { case U(_, int v1, Object v2) when no() -> 0; case U(I(int v3, var v3w), var v4, var v5) when no() -> 1; case U(_, var v7, _) -> 2; default -> 9; }; }
static int f61(Object o) { return switch (o) { case T(int v0, int v1, _) when no() -> 0; case T(int v3, var v4, int v5) when no() -> 1; case T(var v6, _, var v8) when no() -> 2; case T(int v9, var v10, int v11) -> 3; default -> 9; }; }
static int f62(Object o) { return switch (o) { case P(M(int v0, String v0w), int v1, int v2) when no() -> 0; case P(String v3, _, int v5) when no() -> 1; case P(var v6, var v7, int v8) -> 2; default -> 9; }; }
static int f63(Object o) { return switch (o) { case M(int v0, var v1) when no() -> 0; case M(var v2, I(_, int v3)) -> 1; default -> 9; }; }
static int f64(Object o) { return switch (o) { case B(var v0, long v1) when no() -> 0; case B(boolean v2, var v3) -> 1; default -> 9; }; }
static int f65(Object o) { return switch (o) { case K(int v0, I(var v1, _), _) when no() -> 0; case K(int v3, M(int v4, String v4w), _) when no() -> 1; case K(int v6, String v7, _) -> 2; default -> 9; }; }
static int f66(Object o) { return switch (o) { case P(Integer v0, _, int v2) when no() -> 0; case P(var v3, int v4, var v5) when no() -> 1; case P(var v6, _, _) when no() -> 2; case P(Object v9, _, _) -> 3; default -> 9; }; }
static int f67(Object o) { return switch (o) { case B(var v0, var v1) when no() -> 0; case B(var v2, var v3) -> 1; default -> 9; }; }
static int f68(Object o) { return switch (o) { case P(M(int v0, String v0w), var v1, int v2) when no() -> 0; case P(I(_, int v3), _, int v5) when no() -> 1; case P(var v6, var v7, int v8) -> 2; default -> 9; }; }
static int f69(Object o) { return switch (o) { case M(int v0, Integer v1) when no() -> 0; case M(_, I(int v3, var v3w)) when no() -> 1; case M(_, Integer v5) -> 2; default -> 9; }; }
public static void main(String[] a) {log.setLength(0); f0(new I(1, 1)); System.out.println("case I(int v0, var v1) when no -> 0; case I(int v2, _) when no -> 1; case I(int v4, int v5) -> 2;".concat("   ") + log);
log.setLength(0); f1(new K(1, "s", 1)); System.out.println("case K(_, var v1, int v2) when no -> 0; case K(_, String v4, _) when no -> 1;".concat("   ") + log);
log.setLength(0); f2(new K(1, new I(3, 4), 1)); System.out.println("case K(_, I(_, int v1), int v2) when no -> 0; case K(_, Object v4, int v5) when no -> 1; case K(int v6, I(_, int v7), var v8) when no -> 2;".concat("   ") + log);
log.setLength(0); f3(new O("s", new I(3, 4), "s")); System.out.println("case O(Integer v0, Integer v1, Integer v2) when no -> 0; case O(I(_, int v3), M(int v4, String v4w), String v5) when no -> 1; case O(String v6, var v7, I(int v8, var v8w)) when no -> 2;".concat("   ") + log);
log.setLength(0); f4(new M(1, "s")); System.out.println("case M(var v0, Integer v1) when no -> 0; case M(int v2, I(_, int v3)) when no -> 1; case M(_, I(int v5, var v5w)) when no -> 2; case M(int v6, I(int v7, var v7w)) -> 3;".concat("   ") + log);
log.setLength(0); f5(new J(1)); System.out.println("case J(var v0) when no -> 0; case J(var v1) when no -> 1;".concat("   ") + log);
log.setLength(0); f6(new P(new M(5, "m"), 1, 1)); System.out.println("case P(I(var v0, _), _, _) when no -> 0; case P(I(int v3, var v3w), int v4, _) when no -> 1; case P(Object v6, var v7, int v8) -> 2;".concat("   ") + log);
log.setLength(0); f7(new U(new I(3, 4), 1, new M(5, "m"))); System.out.println("case U(Object v0, int v1, Integer v2) when no -> 0; case U(String v3, _, I(int v5, var v5w)) when no -> 1; case U(Object v6, _, I(_, int v8)) when no -> 2;".concat("   ") + log);
log.setLength(0); f8(new L("s", new M(5, "m"))); System.out.println("case L(I(var v0, _), Integer v1) when no -> 0; case L(I(int v2, var v2w), I(var v3, _)) -> 1;".concat("   ") + log);
log.setLength(0); f9(new M(1, "s")); System.out.println("case M(int v0, Object v1) when no -> 0; case M(int v2, Integer v3) when no -> 1; case M(var v4, var v5) -> 2;".concat("   ") + log);
log.setLength(0); f10(new J(1)); System.out.println("case J(var v0) when no -> 0; case J(_) -> 1;".concat("   ") + log);
log.setLength(0); f11(new T(1, 1, 1)); System.out.println("case T(_, var v1, _) when no -> 0; case T(_, int v4, int v5) when no -> 1; case T(var v6, int v7, _) -> 2;".concat("   ") + log);
log.setLength(0); f12(new J(1)); System.out.println("case J(var v0) when no -> 0; case J(var v1) -> 1;".concat("   ") + log);
log.setLength(0); f13(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(int v1) when no -> 1; case J(int v2) -> 2;".concat("   ") + log);
log.setLength(0); f14(new T(1, 1, 1)); System.out.println("case T(int v0, int v1, int v2) when no -> 0; case T(int v3, _, _) when no -> 1; case T(int v6, _, int v8) -> 2;".concat("   ") + log);
log.setLength(0); f15(new T(1, 1, 1)); System.out.println("case T(_, var v1, _) when no -> 0; case T(_, _, _) -> 1;".concat("   ") + log);
log.setLength(0); f16(new K(1, "s", 1)); System.out.println("case K(int v0, M(int v1, String v1w), int v2) when no -> 0; case K(_, I(var v4, _), var v5) when no -> 1; case K(_, I(var v7, _), var v8) when no -> 2;".concat("   ") + log);
log.setLength(0); f17(new K(1, new I(3, 4), 1)); System.out.println("case K(_, Integer v1, var v2) when no -> 0; case K(_, I(_, int v4), _) when no -> 1; case K(int v6, String v7, _) when no -> 2;".concat("   ") + log);
log.setLength(0); f18(new L(new M(5, "m"), new I(3, 4))); System.out.println("case L(Integer v0, I(_, int v1)) when no -> 0; case L(_, Integer v3) -> 1;".concat("   ") + log);
log.setLength(0); f19(new K(1, new I(3, 4), 1)); System.out.println("case K(int v0, _, _) when no -> 0; case K(int v3, String v4, var v5) when no -> 1; case K(_, _, var v8) when no -> 2; case K(_, Integer v10, var v11) -> 3;".concat("   ") + log);
log.setLength(0); f20(new L(new I(3, 4), new M(5, "m"))); System.out.println("case L(String v0, I(var v1, _)) when no -> 0; case L(I(_, int v2), Integer v3) when no -> 1; case L(Integer v4, Integer v5) -> 2;".concat("   ") + log);
log.setLength(0); f21(new B(true, 5L)); System.out.println("case B(boolean v0, long v1) when no -> 0; case B(boolean v2, var v3) -> 1;".concat("   ") + log);
log.setLength(0); f22(new J(1)); System.out.println("case J(_) when no -> 0; case J(int v1) when no -> 1; case J(var v2) when no -> 2;".concat("   ") + log);
log.setLength(0); f23(new J(1)); System.out.println("case J(var v0) when no -> 0; case J(var v1) -> 1;".concat("   ") + log);
log.setLength(0); f24(new I(1, 1)); System.out.println("case I(var v0, var v1) when no -> 0; case I(var v2, var v3) when no -> 1; case I(int v4, _) -> 2;".concat("   ") + log);
log.setLength(0); f25(new L(new M(5, "m"), "s")); System.out.println("case L(var v0, M(int v1, String v1w)) when no -> 0; case L(I(int v2, var v2w), Object v3) -> 1;".concat("   ") + log);
log.setLength(0); f26(new I(1, 1)); System.out.println("case I(_, var v1) when no -> 0; case I(var v2, _) when no -> 1; case I(var v4, _) -> 2;".concat("   ") + log);
log.setLength(0); f27(new T(1, 1, 1)); System.out.println("case T(var v0, var v1, _) when no -> 0; case T(int v3, _, int v5) when no -> 1; case T(var v6, int v7, _) when no -> 2;".concat("   ") + log);
log.setLength(0); f28(new L("s", new I(3, 4))); System.out.println("case L(I(_, int v0), I(int v1, var v1w)) when no -> 0; case L(_, Object v3) -> 1;".concat("   ") + log);
log.setLength(0); f29(new L("s", new M(5, "m"))); System.out.println("case L(I(_, int v0), var v1) when no -> 0; case L(String v2, _) when no -> 1; case L(I(int v4, var v4w), String v5) -> 2;".concat("   ") + log);
log.setLength(0); f30(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(int v1) when no -> 1; case J(int v2) when no -> 2; case J(var v3) -> 3;".concat("   ") + log);
log.setLength(0); f31(new J(1)); System.out.println("case J(var v0) when no -> 0; case J(var v1) when no -> 1; case J(_) -> 2;".concat("   ") + log);
log.setLength(0); f32(new U("s", 1, "s")); System.out.println("case U(Integer v0, int v1, Object v2) when no -> 0; case U(I(var v3, _), var v4, String v5) when no -> 1; case U(I(_, int v6), var v7, I(_, int v8)) when no -> 2;".concat("   ") + log);
log.setLength(0); f33(new U(new I(3, 4), 1, "s")); System.out.println("case U(String v0, _, I(_, int v2)) when no -> 0; case U(I(var v3, _), var v4, var v5) when no -> 1; case U(M(int v6, String v6w), var v7, I(_, int v8)) when no -> 2;".concat("   ") + log);
log.setLength(0); f34(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(_) -> 1;".concat("   ") + log);
log.setLength(0); f35(new L(new I(3, 4), new I(3, 4))); System.out.println("case L(I(_, int v0), I(var v1, _)) when no -> 0; case L(Integer v2, _) -> 1;".concat("   ") + log);
log.setLength(0); f36(new T(1, 1, 1)); System.out.println("case T(var v0, _, var v2) when no -> 0; case T(var v3, int v4, int v5) when no -> 1; case T(_, int v7, var v8) when no -> 2; case T(int v9, int v10, int v11) -> 3;".concat("   ") + log);
log.setLength(0); f37(new T(1, 1, 1)); System.out.println("case T(_, var v1, var v2) when no -> 0; case T(int v3, int v4, _) when no -> 1; case T(int v6, var v7, _) -> 2;".concat("   ") + log);
log.setLength(0); f38(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(_) when no -> 1; case J(var v2) -> 2;".concat("   ") + log);
log.setLength(0); f39(new I(1, 1)); System.out.println("case I(_, var v1) when no -> 0; case I(var v2, var v3) when no -> 1; case I(_, int v5) -> 2;".concat("   ") + log);
log.setLength(0); f40(new M(1, new I(3, 4))); System.out.println("case M(_, Integer v1) when no -> 0; case M(_, M(int v3, String v3w)) when no -> 1; case M(_, var v5) when no -> 2; case M(var v6, var v7) -> 3;".concat("   ") + log);
log.setLength(0); f41(new P(new I(3, 4), 1, 1)); System.out.println("case P(M(int v0, String v0w), var v1, _) when no -> 0; case P(_, _, int v5) when no -> 1; case P(var v6, int v7, _) -> 2;".concat("   ") + log);
log.setLength(0); f42(new K(1, new M(5, "m"), 1)); System.out.println("case K(var v0, I(var v1, _), int v2) when no -> 0; case K(int v3, I(var v4, _), _) when no -> 1;".concat("   ") + log);
log.setLength(0); f43(new B(true, 5L)); System.out.println("case B(var v0, long v1) when no -> 0; case B(var v2, var v3) when no -> 1; case B(boolean v4, var v5) -> 2;".concat("   ") + log);
log.setLength(0); f44(new L(new M(5, "m"), new I(3, 4))); System.out.println("case L(I(var v0, _), _) when no -> 0; case L(var v2, Integer v3) -> 1;".concat("   ") + log);
log.setLength(0); f45(new P(new I(3, 4), 1, 1)); System.out.println("case P(I(int v0, var v0w), int v1, int v2) when no -> 0; case P(_, int v4, int v5) when no -> 1; case P(Object v6, int v7, int v8) -> 2;".concat("   ") + log);
log.setLength(0); f46(new P(new I(3, 4), 1, 1)); System.out.println("case P(Integer v0, int v1, var v2) when no -> 0; case P(I(_, int v3), var v4, var v5) -> 1;".concat("   ") + log);
log.setLength(0); f47(new O("s", new I(3, 4), "s")); System.out.println("case O(Object v0, Object v1, I(_, int v2)) when no -> 0; case O(var v3, M(int v4, String v4w), _) when no -> 1;".concat("   ") + log);
log.setLength(0); f48(new K(1, new M(5, "m"), 1)); System.out.println("case K(var v0, _, _) when no -> 0; case K(_, Object v4, var v5) when no -> 1;".concat("   ") + log);
log.setLength(0); f49(new J(1)); System.out.println("case J(_) when no -> 0; case J(var v1) when no -> 1; case J(var v2) -> 2;".concat("   ") + log);
log.setLength(0); f50(new U("s", 1, new M(5, "m"))); System.out.println("case U(_, _, String v2) when no -> 0; case U(M(int v3, String v3w), int v4, Integer v5) -> 1;".concat("   ") + log);
log.setLength(0); f51(new P(new I(3, 4), 1, 1)); System.out.println("case P(_, _, int v2) when no -> 0; case P(I(var v3, _), int v4, var v5) -> 1;".concat("   ") + log);
log.setLength(0); f52(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(var v1) when no -> 1; case J(_) -> 2;".concat("   ") + log);
log.setLength(0); f53(new T(1, 1, 1)); System.out.println("case T(var v0, _, _) when no -> 0; case T(var v3, int v4, var v5) when no -> 1; case T(var v6, _, _) -> 2;".concat("   ") + log);
log.setLength(0); f54(new I(1, 1)); System.out.println("case I(var v0, _) when no -> 0; case I(var v2, _) -> 1;".concat("   ") + log);
log.setLength(0); f55(new J(1)); System.out.println("case J(int v0) when no -> 0; case J(_) when no -> 1; case J(_) -> 2;".concat("   ") + log);
log.setLength(0); f56(new U(new I(3, 4), 1, new I(3, 4))); System.out.println("case U(I(var v0, _), _, M(int v2, String v2w)) when no -> 0; case U(M(int v3, String v3w), int v4, String v5) when no -> 1; case U(Integer v6, _, String v8) -> 2;".concat("   ") + log);
log.setLength(0); f57(new T(1, 1, 1)); System.out.println("case T(var v0, int v1, int v2) when no -> 0; case T(var v3, _, int v5) -> 1;".concat("   ") + log);
log.setLength(0); f58(new U(new I(3, 4), 1, new I(3, 4))); System.out.println("case U(Integer v0, int v1, M(int v2, String v2w)) when no -> 0; case U(_, var v4, String v5) when no -> 1; case U(_, var v7, Object v8) when no -> 2;".concat("   ") + log);
log.setLength(0); f59(new I(1, 1)); System.out.println("case I(_, _) when no -> 0; case I(int v2, var v3) when no -> 1; case I(int v4, _) -> 2;".concat("   ") + log);
log.setLength(0); f60(new U("s", 1, "s")); System.out.println("case U(_, int v1, Object v2) when no -> 0; case U(I(int v3, var v3w), var v4, var v5) when no -> 1; case U(_, var v7, _) -> 2;".concat("   ") + log);
log.setLength(0); f61(new T(1, 1, 1)); System.out.println("case T(int v0, int v1, _) when no -> 0; case T(int v3, var v4, int v5) when no -> 1; case T(var v6, _, var v8) when no -> 2; case T(int v9, var v10, int v11) -> 3;".concat("   ") + log);
log.setLength(0); f62(new P("s", 1, 1)); System.out.println("case P(M(int v0, String v0w), int v1, int v2) when no -> 0; case P(String v3, _, int v5) when no -> 1; case P(var v6, var v7, int v8) -> 2;".concat("   ") + log);
log.setLength(0); f63(new M(1, new I(3, 4))); System.out.println("case M(int v0, var v1) when no -> 0; case M(var v2, I(_, int v3)) -> 1;".concat("   ") + log);
log.setLength(0); f64(new B(true, 5L)); System.out.println("case B(var v0, long v1) when no -> 0; case B(boolean v2, var v3) -> 1;".concat("   ") + log);
log.setLength(0); f65(new K(1, new I(3, 4), 1)); System.out.println("case K(int v0, I(var v1, _), _) when no -> 0; case K(int v3, M(int v4, String v4w), _) when no -> 1; case K(int v6, String v7, _) -> 2;".concat("   ") + log);
log.setLength(0); f66(new P(new M(5, "m"), 1, 1)); System.out.println("case P(Integer v0, _, int v2) when no -> 0; case P(var v3, int v4, var v5) when no -> 1; case P(var v6, _, _) when no -> 2; case P(Object v9, _, _) -> 3;".concat("   ") + log);
log.setLength(0); f67(new B(true, 5L)); System.out.println("case B(var v0, var v1) when no -> 0; case B(var v2, var v3) -> 1;".concat("   ") + log);
log.setLength(0); f68(new P("s", 1, 1)); System.out.println("case P(M(int v0, String v0w), var v1, int v2) when no -> 0; case P(I(_, int v3), _, int v5) when no -> 1; case P(var v6, var v7, int v8) -> 2;".concat("   ") + log);
log.setLength(0); f69(new M(1, new I(3, 4))); System.out.println("case M(int v0, Integer v1) when no -> 0; case M(_, I(int v3, var v3w)) when no -> 1; case M(_, Integer v5) -> 2;".concat("   ") + log);}}
