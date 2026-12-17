package il.morin.keyboard;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
/** Same rule path used by the existing production-JNI host harness. */
public final class RuleBaseline {
    private static String decode(String s){return new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception{
        for(String line:Files.readAllLines(Paths.get(args[0]),StandardCharsets.UTF_8)){
            String[] fields=line.split("\t",-1);
            String text=CorrectionEngine.correct(decode(fields[1]),"",decode(fields[2]),Collections.emptyList(),true,false).text;
            System.out.println(fields[0]+"\t"+Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8)));
        }
    }
}
