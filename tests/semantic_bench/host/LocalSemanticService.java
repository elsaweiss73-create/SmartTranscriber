package il.morin.keyboard;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Host harness calls the exact production JNI implementation and Java output guard. */
public final class LocalSemanticService {
    private static native byte[] nativeCorrect(byte[] path,byte[] system,byte[] text,long id,int threads);
    private static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static String decode(String s){return new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);}
    private static String encode(String s){return Base64.getEncoder().encodeToString(bytes(s==null?"":s));}
    public static void main(String[] args)throws Exception{
        System.load(Paths.get(args[0]).toAbsolutePath().toString());
        String system=SemanticPrompt.SYSTEM;
        long id=0;
        for(String line:Files.readAllLines(Paths.get(args[2]),StandardCharsets.UTF_8)){
            String[] parts=line.split("\t",-1);String input=decode(parts[1]),hint=decode(parts[2]);
            String baseline=CorrectionEngine.correct(input,"",hint,Collections.emptyList(),true,false).text;
            String request=SemanticPrompt.request(baseline,hint);
            long start=System.nanoTime();
            byte[] output=nativeCorrect(bytes(args[1]),bytes(system),bytes(request),++id,4);
            long ms=(System.nanoTime()-start)/1000000L;
            String raw=output==null?null:new String(output,StandardCharsets.UTF_8);
            String guarded=SemanticGuard.validateContextual(baseline,raw,hint);
            System.out.println(parts[0]+"\t"+ms+"\t"+(guarded!=null)+"\t"+encode(raw)+"\t"+encode(guarded==null?baseline:guarded));
        }
    }
}
