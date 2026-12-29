// A failure in the value before `instanceof` with a variable is on the line of `instanceof`.
class PatternValue { static int g = 3;
 static void a() { 
     boolean v5 =
     !((Object) (short) (1 / (g - 3))
  instanceof Short) || ' ' < 27 ==
  true; }
 static void b() { 
     boolean v5 =
     !((Object) (short) (1 / (g - 3))
  instanceof Short q) || ' ' < 27 ==
  true; }
 static void c() { 
     boolean v5 =
     !((Object) (short) (1 / (g - 3))
  instanceof Short q); }
 static void d() { 
     if (
     !((Object) (short) (1 / (g - 3))
  instanceof Short q) || ' ' < 27 ==
  true); }
 static void e() { 
     f(1,
     !((Object) (short) (1 / (g - 3))
  instanceof Short q) || g < 27 ==
  true); }
 static void f(int a, boolean b){}
 static void t(int k, Runnable r){ try { r.run(); } catch (Throwable e) { System.out.println(k+" "+e.getStackTrace()[0]); } }
 public static void main(String[] a) { t(1,()->a());t(2,()->b());t(3,()->c());t(4,()->d());t(5,()->e()); } }
