import java.util.*;
public class TreeLines {
  static int left; static String who="";
  static void hit(String w){ if(--left==0){who=w; throw new RuntimeException("x");} }
  static class C implements Comparable<C>{int g; C(int g){this.g=g;} public int hashCode(){return 7;} public boolean equals(Object o){hit("e"); return o instanceof C && ((C)o).g==g;} public int compareTo(C o){hit("c");return Integer.compare(g,o.g);}}
  static class D implements Comparable<D>{int g; D(int g){this.g=g;} public int hashCode(){return 7;} public boolean equals(Object o){hit("e"); return o instanceof D && ((D)o).g==g;} public int compareTo(D o){hit("c");return Integer.compare(g,o.g);}}
  public static void main(String[] a){ TreeSet0 seen=new TreeSet0();
    for(int k=0;k<8;k++) for(int n=1;n<40;n++){ Map<Object,Integer> m=new HashMap<>(); left=1<<30; for(int i=0;i<30;i++)m.put(i%2==0?(Object)new C(i*7%30):new D(i*7%30),i); Object q=k%2==0?(Object)new C(100+k):new D(k);
      left=n; try{ if(k<4)m.put(q,1); else if(k<6) m.get(q); else m.remove(q); }catch(RuntimeException e){ StringBuilder b=new StringBuilder(k/2+who); String last=""; for(StackTraceElement s:e.getStackTrace()){ String t=s.getMethodName()+":"+s.getLineNumber(); if(s.getClassName().startsWith("java")&&!t.equals(last))b.append(" "+t); last=t;} seen.add(b.toString()); } } }
  static class TreeSet0{ List<String> l=new ArrayList<>(); void add(String s){ if(!l.contains(s)){l.add(s);System.out.println(s);} } }
}
