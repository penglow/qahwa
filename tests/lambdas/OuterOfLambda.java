public class OuterOfLambda {
  OuterOfLambda h; String fs; int k;
  static void t(Runnable r){try{r.run();}catch(NullPointerException e){System.out.println(e.getMessage());}}
  class L{ Runnable f=()->h.fs.length(); L me;
    { t(()->h.fs.length()); t(()->{Runnable q=()->h.fs.length();q.run();}); t(()->me.f.run()); t(()->OuterOfLambda.this.h.k++); t(()->System.out.println(me.me)); }
    L(){ t(()->h.fs.length()); t(()->{Runnable q=()->h.fs.length();q.run();}); t(()->L.this.me.f.run()); t(()->me.f.run()); t(()->{t(()->me.f.run()); h.fs.length();}); t(()->{fs.length();}); t(f); m(); }
    L(int x){ this(); t(()->h.fs.length()); }
    void m(){ t(()->h.fs.length()); }
    class M { M(){ t(()->h.fs.length()); t(()->me.f.run()); t(()->fs.length()); t(()->{ me.f.run(); h.fs.length();}); } Runnable g=()->h.fs.length(); }
  }
  public static void main(String[] a){ L l=new OuterOfLambda().new L(3); t(l.f); L.M m=l.new M(); t(m.g);
    class Q{ Q z; Q(){ t(()->z.z.toString()); } } new Q(); new OuterOfLambda().q(); }
  void q(){ class Z{ Z(){ t(()->h.fs.length()); } } new Z(); new Object(){ { t(()->h.fs.length()); } void r(){t(()->h.fs.length());} }.r(); }
}
