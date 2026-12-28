import java.util.*;
public class DisjointQuestions {
  static StringBuilder log=new StringBuilder();
  static class C extends AbstractCollection<Object>{ String n; List<Object> l; C(String n,Object...o){this.n=n;l=Arrays.asList(o);} public int size(){log.append(n+".size ");return l.size();} public Iterator<Object> iterator(){log.append(n+".it ");return l.iterator();} public boolean contains(Object o){log.append(n+".has"+o+" ");return l.contains(o);} public boolean isEmpty(){log.append(n+".empty ");return l.isEmpty();}}
  static class T extends AbstractSet<Object>{ String n; List<Object> l; T(String n,Object...o){this.n=n;l=Arrays.asList(o);} public int size(){log.append(n+".size ");return l.size();} public Iterator<Object> iterator(){log.append(n+".it ");return l.iterator();} public boolean contains(Object o){log.append(n+".has"+o+" ");return l.contains(o);} public boolean isEmpty(){log.append(n+".empty ");return l.isEmpty();}}
  static void t(Collection<?> a,Collection<?> b){ log.setLength(0); boolean r=Collections.disjoint(a,b); System.out.println(r+" "+log);}
  static Collection<Object> mk(boolean set,String n,Object...o){return set?new T(n,o):new C(n,o);}
  public static void main(String[] x){ for(int k=0;k<4;k++){ boolean p=(k&1)!=0,q=(k&2)!=0; System.out.println(p+" "+q); t(mk(p,"a",1,2,3),mk(q,"b",4,5)); t(mk(p,"a",1,2),mk(q,"b",4,5,6)); t(mk(p,"a",1,2),mk(q,"b",4,5)); t(mk(p,"a"),mk(q,"b",4,5)); t(mk(p,"a",1),mk(q,"b")); t(mk(p,"a",1),mk(q,"b",1)); } }
}
