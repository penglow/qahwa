import java.util.*;
public class TreeQuestions {
  static StringBuilder log=new StringBuilder();
  static class K implements Comparable<K>{ int g; K(int g){this.g=g;} public int hashCode(){return 7;} public boolean equals(Object o){log.append(this+"="+o+" ");return false;} public int compareTo(K o){log.append(this+"c"+o+" ");return Integer.compare(g,o.g);} public String toString(){return getClass().getName().substring(3)+g;} }
  static class A extends K{A(int g){super(g);}} static class B extends K{B(int g){super(g);}} static class C implements Comparable<C>{int g; C(int g){this.g=g;} public int hashCode(){return 7;} public boolean equals(Object o){log.append(this+"="+o+" ");return o instanceof C && ((C)o).g==g;} public int compareTo(C o){log.append(this+"c"+o+" ");return Integer.compare(g,o.g);} public String toString(){return "C"+g;}}
  static class D implements Comparable<D>{int g; D(int g){this.g=g;} public int hashCode(){return 7;} public boolean equals(Object o){log.append(this+"="+o+" ");return o instanceof D && ((D)o).g==g;} public int compareTo(D o){log.append(this+"c"+o+" ");return Integer.compare(g,o.g);} public String toString(){return "D"+g;}}
  public static void main(String[] a){ int s=17; Map<Object,Integer> m=new HashMap<>();
    for(int i=0;i<400;i++){ s=s*1103515245+12345; int q=(s>>>16)%2, j=(s>>>8)%40; if(j<0)j=-j; Object k=q==0?new C(j):new D(j); log.setLength(0); String w;
      switch(i%7){ case 0,1,2,3->{m.put(k,i);w="put";} case 4->{m.get(k);w="get";} case 5->{m.merge(k,1,Integer::sum);w="merge";} default->{m.putIfAbsent(k,i);w="pia";} }
      if(i%11==0)m.remove(k);
      System.out.println(w+" "+k+": "+log); } }
}
