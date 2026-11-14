package errorgame.data;
import java.util.*;
/** 탭으로 필드를 나누고, 필드 안의 역슬래시/개행/탭을 명시적으로 복원한다. */
public final class TextFields {
 private TextFields(){}
 public static String encode(String s){return s.replace("\\","\\\\").replace("\t","\\t").replace("\n","\\n").replace("\r","\\r");}
 public static String decode(String s){
  StringBuilder out=new StringBuilder();
  for(int i=0;i<s.length();i++){
   char c=s.charAt(i);
   if(c!='\\'){out.append(c);continue;}
   if(++i==s.length())throw new IllegalArgumentException("끝나지 않은 이스케이프");
   out.append(switch(s.charAt(i)){case '\\'->'\\';case 'n'->'\n';case 'r'->'\r';case 't'->'\t';default->throw new IllegalArgumentException("지원하지 않는 이스케이프");});
  }return out.toString();
 }
 public static String[] split(String line){return Arrays.stream(line.split("\\t",-1)).map(TextFields::decode).toArray(String[]::new);}
 public static String join(String... fields){return String.join("\t",Arrays.stream(fields).map(TextFields::encode).toList());}
}
