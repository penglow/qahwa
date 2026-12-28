public class HiddenSwitches {
  static String s,ok="a"; static int[] sa;
  static void t(Runnable r){try{r.run();}catch(NullPointerException e){System.out.println(e.getMessage().substring(41));}}
  public static void main(String[] a){
    t(()->{ int z=switch(ok){case "a"->1; default->0;}; int y=switch(s){case "a"->1;default->2;}; });
    t(()->{ int z=switch(ok){case "a"->1; default->0;}; int y=switch(ok){case "a"->1; default->0;}; switch(s){case "a":}  });
    t(()->{ switch(ok){case "a":} int y=switch(s){case "a"->1;default->2;}; });
    t(()->{ System.out.print(switch(ok){case "a"->""; default->"";}); switch(s){case "a":}  });
    t(()->{ String z; z=switch(ok){case "a"->""; default->"";}; switch(s){case "a":}  });
    t(()->{ try{ switch(ok){case "a":} }finally{ } switch(s){case "a":} });
    t(()->{ try{ switch(ok){case "a":} }finally{ sa=null; } switch(s){case "a":} });
    t(()->{ try{ sa=null; }finally{ switch(ok){case "a":} } switch(s){case "a":} });
    t(()->{ try{ switch(ok){case "a":} }catch(RuntimeException e){ } switch(s){case "a":} });
    t(()->{ try{ switch(ok){case "a":} s.length(); }catch(RuntimeException e){ switch(s){case "a":} } });
    t(()->{ if(ok!=null) {switch(ok){case "a":}} else {switch(ok){case "a":}} switch(s){case "a":} });
    t(()->{ for(;;){switch(ok){case "a":} break;} switch(s){case "a":} });
    t(()->{ for(int i=0;i<1;i++)switch(ok){case "a":default:} switch(s){case "a":} });
    t(()->{ switch(ok){case "a"->{}default->{}} switch(s){case "a"->{}} });
    t(()->{ switch(ok){case "a"->{switch(ok){case "a"->{}default->{}}}default->{}} switch(s){case "a"->{}} });
    t(()->{ switch(ok){case "a": int z=0; } switch(s){case "a"->{}} });
    t(()->{ switch(ok){case "a": break; case "b": break; } switch(ok){case "a": break; case "b": break; } switch(s){case "a"->{}} });
  }
}
