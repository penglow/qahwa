import java.util.*;

public class CloneCollectionsSubclasses {
    static int llAdds = 0;

    static class SubAL extends ArrayList<String> { int tag = 1; }
    static class SubLL extends LinkedList<String> {
        int tag = 2;
        public boolean add(String s) { llAdds++; return super.add(s); }
    }
    static class SubAD extends ArrayDeque<String> { int tag = 3; }
    static class SubVec extends Vector<String> { int tag = 4; }
    static class SubStack extends Stack<String> { int tag = 5; }
    static class SubHM extends HashMap<String, Integer> { int tag = 6; }
    static class SubLHM extends LinkedHashMap<String, Integer> { int tag = 7; }
    static class SubHS extends HashSet<String> { int tag = 8; }
    static class SubTM extends TreeMap<String, Integer> { int tag = 9; }
    static class SubTS extends TreeSet<String> { int tag = 10; }

    public static void main(String[] args) {
        SubAL al = new SubAL(); al.add("a"); al.add("b"); al.tag = 11;
        SubAL al2 = (SubAL) al.clone(); al2.add("c");
        System.out.println("AL:" + (al2.getClass() == SubAL.class) + "," + al2.tag + "," + al + "," + al2);

        SubLL ll = new SubLL(); ll.add("x"); ll.add("y"); ll.tag = 22;
        llAdds = 0;
        SubLL ll2 = (SubLL) ll.clone(); ll2.add("z");
        System.out.println("LL:" + (ll2.getClass() == SubLL.class) + "," + ll2.tag + "," + llAdds + "," + ll + "," + ll2);

        SubAD ad = new SubAD(); ad.add("p"); ad.add("q"); ad.tag = 33;
        SubAD ad2 = (SubAD) ad.clone(); ad2.add("r");
        System.out.println("AD:" + (ad2.getClass() == SubAD.class) + "," + ad2.tag + "," + ad + "," + ad2);

        SubVec v = new SubVec(); v.add("u"); v.tag = 44;
        SubVec v2 = (SubVec) v.clone(); v2.add("w");
        System.out.println("Vec:" + (v2.getClass() == SubVec.class) + "," + v2.tag + "," + v + "," + v2);

        SubStack st = new SubStack(); st.push("s1"); st.tag = 55;
        SubStack st2 = (SubStack) st.clone(); st2.push("s2");
        System.out.println("St:" + (st2.getClass() == SubStack.class) + "," + st2.tag + "," + st + "," + st2);

        SubHM hm = new SubHM(); hm.put("k", 1); hm.tag = 66;
        SubHM hm2 = (SubHM) hm.clone(); hm2.put("m", 2);
        System.out.println("HM:" + (hm2.getClass() == SubHM.class) + "," + hm2.tag + "," + hm.size() + "," + hm2.size());

        SubLHM lhm = new SubLHM(); lhm.put("a", 1); lhm.put("b", 2); lhm.tag = 77;
        SubLHM lhm2 = (SubLHM) lhm.clone(); lhm2.put("c", 3);
        System.out.println("LHM:" + (lhm2.getClass() == SubLHM.class) + "," + lhm2.tag + "," + lhm + "," + lhm2);

        SubHS hs = new SubHS(); hs.add("h"); hs.tag = 88;
        SubHS hs2 = (SubHS) hs.clone(); hs2.add("i");
        System.out.println("HS:" + (hs2.getClass() == SubHS.class) + "," + hs2.tag + "," + hs.size() + "," + hs2.size());

        SubTM tm = new SubTM(); tm.put("t", 1); tm.put("s", 2); tm.tag = 99;
        SubTM tm2 = (SubTM) tm.clone(); tm2.put("u", 3);
        System.out.println("TM:" + (tm2.getClass() == SubTM.class) + "," + tm2.tag + "," + tm + "," + tm2);

        SubTS ts = new SubTS(); ts.add("z"); ts.add("a"); ts.tag = 111;
        SubTS ts2 = (SubTS) ts.clone(); ts2.add("m");
        System.out.println("TS:" + (ts2.getClass() == SubTS.class) + "," + ts2.tag + "," + ts + "," + ts2);

        TreeSet<String> desc = (TreeSet<String>) ts.descendingSet();
        TreeSet<String> desc2 = (TreeSet<String>) desc.clone();
        System.out.println("descClone:" + desc2 + "," + desc2.size());
    }
}
