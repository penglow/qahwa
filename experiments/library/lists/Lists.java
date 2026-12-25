import java.util.*;
public class Lists {
 interface R { void run() throws Throwable; }
 static void t(String n, R r) { try { r.run(); System.out.println(n+": ok"); } catch (Throwable e) { StringBuilder b = new StringBuilder(); for (StackTraceElement s : e.getStackTrace()) { if (s.getClassName().startsWith("Lists")) break; b.append(" <").append(s.getClassName()).append('.').append(s.getMethodName()); } System.out.println(n+": "+e.toString().replaceAll("loader '?app'?","loader app")+b); } }
 static ArrayList<Integer> al(int n){ var l=new ArrayList<Integer>(); for(int i=0;i<n;i++) l.add(i); return l; }
 static LinkedList<Integer> ll(int n){ return new LinkedList<>(al(n)); }
 public static void main(String[] a) {
  t("al.get", () -> al(3).get(3)); t("al.get-1", () -> al(3).get(-1)); t("al.set", () -> al(3).set(3,1)); t("al.add", () -> al(3).add(4,1)); t("al.remove", () -> al(3).remove(3));
  t("al.neg", () -> new ArrayList<Integer>(-1)); t("al.first", () -> al(0).getFirst()); t("al.removeLast", () -> al(0).removeLast()); t("al.sub", () -> al(3).subList(2,1)); t("al.sub2", () -> al(3).subList(0,4)); t("al.sub3", () -> al(3).subList(-1,2));
  t("al.addAllnull", () -> al(3).addAll(null)); t("al.it.next", () -> al(0).iterator().next()); t("al.it.remove", () -> al(1).iterator().remove());
  t("al.cme", () -> { var l=al(4); for (Integer x : l) l.remove(x); });
  t("al.cme second last", () -> { var l=al(4); for (Integer x : l) if (x==2) l.remove(x); System.out.println(l); });
  t("al.sub.cme", () -> { var l=al(4); var s=l.subList(0,2); l.add(1); s.size(); });
  t("ll.get", () -> ll(3).get(3)); t("ll.set", () -> ll(3).set(3,1)); t("ll.add", () -> ll(3).add(4,1)); t("ll.remove()", () -> ll(0).remove()); t("ll.removei", () -> ll(3).remove(5)); t("ll.first", () -> ll(0).getFirst()); t("ll.last", () -> ll(0).getLast()); t("ll.element", () -> ll(0).element()); t("ll.pop", () -> ll(0).pop());
  t("ll.cme", () -> { var l=ll(4); for (Integer x : l) l.remove(x); }); t("ll.next", () -> ll(0).iterator().next());
  t("ll.cme second last", () -> { var l=ll(4); for (Integer x : l) if (x==2) l.remove(x); System.out.println(l); });
  t("List.of.add", () -> List.of(1).add(2)); t("List.of null", () -> List.of(1,null)); t("List.of.contains null", () -> List.of(1).contains(null)); t("asList.add", () -> Arrays.asList(1).add(2)); t("asList.remove", () -> Arrays.asList(1).remove(0)); t("unboxnull", () -> { Integer n=null; int x=n; });
  t("cast", () -> { Object o=1; String s=(String)o; }); t("sort null", () -> { var l=al(2); l.add(null); Collections.sort(l); }); t("sort nc", () -> { List l=new ArrayList(); l.add(1); l.add("a"); Collections.sort(l); }); t("sort nc2", () -> { List l=new ArrayList(); l.add(new Lists()); l.add(new Lists()); Collections.sort(l); });
  var self=new ArrayList<Object>(); self.add(self); self.add(null); System.out.println(self); System.out.println(al(3).hashCode()+" "+ll(3).equals(al(3))+" "+List.of(0,1,2).equals(al(3)));
  System.out.println(new ArrayList<>(List.of(1,2)).getClass()+" "+List.of(1).getClass()+" "+List.of(1,2,3).getClass()+" "+Arrays.asList(1).getClass()+" "+al(3).subList(0,1).getClass());
  Integer i=127,j=127,k=128,l=128; System.out.println((i==j)+" "+(k==l));
 } }
