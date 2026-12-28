import java.util.*;
public class JoinLines {
  static int k; static void hit(){ if(--k==0) throw new RuntimeException("x"); }
  public static void main(String[] a){ for(int w=0;w<3;w++) for(int n=1;n<5;n++){ k=n; final int ww=w; 
    Iterable<CharSequence> it=()->{ if(ww==0&&k==1){k=1;hit();} return new Iterator<CharSequence>(){int i; public boolean hasNext(){ if(ww==0)hit(); return i<4;} public CharSequence next(){ i++; if(ww==1)hit(); return new CharSequence(){ public int length(){return 1;} public char charAt(int i){return 'c';} public CharSequence subSequence(int i,int j){return this;} public String toString(){ if(ww==2)hit(); return "q";} }; } }; };
    try{ System.out.println(String.join(",",it)); }catch(RuntimeException e){ for(StackTraceElement s:e.getStackTrace()) if(s.getClassName().equals("java.lang.String")) System.out.println(w+" "+n+" "+s); } } }
}
