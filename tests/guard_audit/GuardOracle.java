package il.morin.keyboard;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
public class GuardOracle{
  static String d(String s){return new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);}
  static String e(String s){return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
  public static void main(String[] a)throws Exception {
    for(String line:Files.readAllLines(Path.of(a[0]))){
      String[] p=line.split("\t",-1); String raw=d(p[1]),context=d(p[2]),ref=d(p[3]);
      String b=CorrectionEngine.correct(raw,"",context,Collections.emptyList(),true,false).text;
      String out=SemanticGuard.validateContextual(b,ref,context);
      System.out.println(p[0]+"\t"+e(b)+"\t"+p[3]+"\t"+(out==null?"REJECT":e(out)));
    }
  }
}
