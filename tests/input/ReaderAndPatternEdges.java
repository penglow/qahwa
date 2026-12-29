import java.io.*; import java.nio.*; import java.util.*; import java.util.function.*;
public class ReaderAndPatternEdges {
 interface T{ Object g() throws Throwable; } static void t(String n,T s){ String r; try{ r=String.valueOf(s.g()); }catch(Throwable e){ r=e.toString(); } System.out.println(n+": "+r); }
 static class CR extends InputStream { int i=0; public int read() throws IOException { if(i++<3) return 'a'; throw new IOException("bad"); } }
 public static void main(String[] a){
  t("joiner",()->{StringJoiner j=new StringJoiner(","); j.add("a"); return j.merge(j);});
  t("radix group",()->new Scanner("ff,300").nextInt(16));
  t("$00",()->"ab".replaceAll("ab","$00"));
  t("$01 no group",()->"ab".replaceAll("ab","$01"));
  t("cpc",()->"a".codePointCount(1,3));
  t("%8,d",()->String.format("%8,d",5));
  t("%+ X",()->String.format("%+ X",5));
  t("%+ s",()->String.format("%+ s",5));
  t("%-.1c",()->String.format("%-.1c",'c'));
  t("%-#b",()->String.format("%-#b",true));
  t("isr",()->new InputStreamReader(new CR()).read());
  t("read",()->new CR().read(new byte[9]));
  t("isr closed",()->{InputStreamReader i=new InputStreamReader(new CR()); i.close(); return i.getEncoding();});
  t("mark",()->{new StringReader("").mark(-1);return 1;});
  t("allocate",()->CharBuffer.allocate(-1));
  t("emoji",()->new InputStreamReader(new ByteArrayInputStream("ab😀".getBytes())).read(new char[3]));
  t("infinity",()->new Scanner("∞").nextDouble());
 }}
