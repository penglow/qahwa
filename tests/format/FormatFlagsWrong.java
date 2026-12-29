import java.util.*; import java.util.stream.*; import java.util.function.*;
public class FormatFlagsWrong {
 static void f(String k, Object... a){ try { System.out.println(k+" => "+String.format(k,a)); } catch(Exception e){ System.out.println(k+" => "+e.getClass().getSimpleName()+": "+e.getMessage()); } }
 public static void main(String[] z){
  for(String k:new String[]{"%8,d","%05,d","%5é","%-!","%5!","%!","%é","%5y","%-5y","%5.2y","%.2!","%5.2!","%1$!","%1$5!","%#!","% ,!","%5#d","%5-d","%+ s","%+ b","%+ h","%+ c","%+ S","%+ n","%+ %","%-.1c","%-.1d","%-.1x","%-#b","%-#h","%-#c","%-#d","%-#s","%-+s","%-#C","%-#B","%-+S","%+ X","%+ E","%+ G","%+ A","%+ d","%-0X","%-05X","%-05d","%-05E","%-+ X","%#+ X","%+ ,X","%,X","%#G","%,E","%,A","%(A","%-X","%0X","%-S","%#B","%+B","%+C","%-+5X","%.1C","%.1X","%-.1C","%0.1c","%+ .1s","%-#5b","%#+s","%-#+s", "%,s","%0s","%05s","%-0s","%-05s","%-05b","%+ 05s","%-05c","%-,c","%0c","%-0b"}) f(k, 1);
   
 }}
