import java.util.*;
public class ScannerEmptyDelimiter { public static void main(String[] a){ for(String d:new String[]{"\\b","(?=[A-Z])","(?<=o)","^"}){ Scanner s=new Scanner("HelloWorld foo").useDelimiter(d); while(s.hasNext()) System.out.print("["+s.next()+"]"); System.out.println(); } } }
