/** replaceAll, replaceFirst and matches, and what is wrong in a replacement. */
public class ReplaceAll {
 static void    t(java.util.function.Supplier<Object> r){ try{System.out.println("["+r.get()+"]");}catch(Throwable e){System.out.println(e.getClass().getName()+": "+e.getMessage());} }
public static void main(String[] a){
    t(()->"abc".replaceAll("","-"));
    t(()->"aab".replaceAll("a*","x"));
    t(()->"baac".replaceAll("a*","x"));
    t(()->"😀b".replaceAll("","-"));
    t(()->"abc".replaceAll("b","$"));     t(()->"abc".replaceAll("b","\\"));
    t(()->"abc".replaceAll("b","\\$"));
    t(()->"abc".replaceAll("b","<$0>"));
    t(()->"abc".replaceAll("b","$x"));
    t(()->"abc".replaceAll("z","$x"));     t(()->"abab".replaceFirst("b","$0$0"));
    t(()->"abc".replaceAll("b",null));
    t(()->"abc".replaceAll("z",null));
    t(()->"abc".replaceFirst("z",null));
    t(()->"abc".replaceAll(null,"a"));
    t(()->"abc".matches(null));
    t(()->"abc".matches("[a-c]+"));
    t(()->"abc".matches("a"));
    t(()->"abc".matches("a|abc"));      t(()->"a  b".replaceAll("\\s+"," "));
    t(()->"abc".replaceAll("b","$01"));
    t(()->"abc".replaceAll("$","x"));
    t(()->"a\nb\n".replaceAll("$","x"));
    t(()->"a.b".replaceAll("\\b","|"));
    t(()->"xabc".replaceAll("(?<=a)b","_"));
}}
