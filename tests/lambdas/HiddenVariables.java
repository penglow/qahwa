import java.util.*;
public class HiddenVariables {
  static int[] sa; static int[][] sb={null}; static Integer[] one={null}; static String str,ok="a"; static Iterable<Integer> it=()->null; static Integer[][] two={{null}};
  static List<Integer> ln=Arrays.asList((Integer)null);
  static void t(Runnable r){try{r.run();}catch(NullPointerException e){System.out.println(e.getMessage());}}
  interface F{int f(int a);}
  Runnable fld=()->{for(int x:sa);};
  static Runnable sf=()->{switch(str){case "a":}};
  void inst(){ t(()->{for(int x:sa);}); t(()->{ switch(ok){case "a": switch(str){case "b":}}}); }
  public static void main(String[] a){
    t(()->{for(int x:sa);}); t(()->{for(int[] y:sb)for(int x:y);}); t(()->{for(Integer[] y:two)for(int x:y);});
    t(()->{for(int x:it);}); t(()->{for(int q:new int[1])for(int x:it);}); t(()->{for(int x:ln);});
    t(()->{switch(str){case "a":}}); t(()->{switch(ok){case "a":} switch(str){case "a":}});
    t(()->{switch(ok){case "a": switch(str){case "b":}}});
    t(()->{int z=switch(str){case "a"->1;default->2;};});
    t(()->{int z=switch(ok){case "a"->{switch(str){case "q":} yield 1;}default->2;};});
    t(()->{Runnable r=()->{for(int x:sa);};r.run();});
    t(()->{Runnable r=()->{switch(str){case "a":}};switch(ok){case "a":}r.run();});
    t(()->{new Object(){void g(){for(int x:sa);}}.g();}); t(()->{new Object(){void g(){switch(str){case "a":}}}.g();});
    t(()->{class L{void g(){for(int x:one);}} new L().g();});
    t(new HiddenVariables().fld); t(sf); new HiddenVariables().inst();
    switch(ok){case "a": t(()->{switch(str){case "b":}});}
    t(()->{ try(AutoCloseable c=()->{}){ for(int x:one); }catch(NullPointerException e){throw e;}catch(Exception e){} });
    t(()->{ int[] z=null; for(int x:z); }); t(()->{ for(int x:((int[])null)); });
    t(()->{ Integer q=null; switch(q){case 1:} }); t(()->{ char c=0; for(char d: (char[])null) c++; });
    for(int i=0;i<1;i++){ t(()->{for(int x:one);}); }
  }
}
