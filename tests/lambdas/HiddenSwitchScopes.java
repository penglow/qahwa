public class HiddenSwitchScopes {
  static String s,ok="a"; static int[] sa;
  static void t(Runnable r){try{r.run();}catch(NullPointerException e){System.out.println(e.getMessage());}}
  public static void main(String[] a){
    t(()->{ switch(ok){case "a":} Runnable r=()->{switch(s){case "a":}}; r.run(); });
    t(()->{ switch(ok){case "a":} new Object(){void g(){switch(s){case "a":}}}.g(); });
    t(()->{ Runnable r=()->{switch(ok){case "a":}}; r.run(); switch(s){case "b":} });
    t(()->{ new Object(){void g(){switch(ok){case "a":}}}.g(); switch(s){case "b":} });
    t(()->{ switch(ok){case "a":} switch(ok){case "a":} switch(s){case "b":} });
    t(()->{ switch(ok){case "a": switch(ok){case "b":} switch(s){case "b":}} });
    t(()->{ switch(ok){case "a": switch(ok){case "b":}} switch(s){case "b":} });
    t(()->{ int q=1; switch(q){case 1:} for(int i:new int[2]); switch(s){case "b":} });
    t(()->{ switch(ok){} switch(ok){default:} switch(s){case "b":} });
    t(()->{ switch(ok){case "z":} new Object(){void g(){switch(ok){case "a":}} void h(){switch(s){case "a":}}}.h(); });
    t(()->{ new Object(){void g(){switch(ok){case "a":}} void h(){Runnable r=()->{switch(ok){case "a":} switch(s){case "a":}};r.run();}}.h(); });
    t(()->{ int z=switch(ok){case "a"->1; default->0;}; switch(s){case "a":} });
    t(()->{ switch(s){default:} }); t(()->{ switch(s){} });
    t(()->{ switch(s){case "a","b"->{} default->{}} });
    new Object(){ void g(){ t(()->{ switch(s){case "a":} }); switch(ok){case "a":} t(()->{ switch(s){case "a":} for(int x:sa); }); } }.g();
    t(()->{ switch(ok){case "a": switch(ok){case "a": switch(s){case "b":} switch(s){case "c":}}} });
    t(()->{ try{ switch(ok){case "a":} }finally{ switch(s){case "a":} } });
    t(()->{ switch(ok){case "a":} for(int x:sa); });
  }
}
