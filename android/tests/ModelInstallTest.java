package il.morin.keyboard;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
public final class ModelInstallTest {
    static int checks;
    static void yes(boolean b){checks++;if(!b)throw new AssertionError("Check "+checks);}
    static void reject(byte[] bytes,long size,String hash,ModelVerifier.Cancellation cancel)throws Exception{
        try{ModelVerifier.copy(new ByteArrayInputStream(bytes),new ByteArrayOutputStream(),size,hash,cancel);throw new AssertionError("Bad data accepted");}
        catch(IOException expected){checks++;}
    }
    public static void main(String[] args)throws Exception{
        long gb=1024L*1024*1024;
        yes(ModelCatalog.select(6*gb,8*gb)==ModelCatalog.MEDIUM);
        yes(ModelCatalog.select(2*gb,8*gb)==null);
        yes(ModelCatalog.select(6*gb,1_500_000_000L)==null);
        yes(ModelCatalog.select(4*gb,3*gb)==ModelCatalog.MEDIUM);
        yes(ModelCatalog.select(3500L*1024*1024,8*gb)==ModelCatalog.HEBREW);
        yes(ModelCatalog.select(6*gb,2_500_000_000L)==ModelCatalog.HEBREW);
        yes(ModelCatalog.select(gb,8*gb)==null);
        yes(ModelCatalog.byId("qwen-light")==null);
        yes(ModelCatalog.byId("qwen-medium")==ModelCatalog.MEDIUM);
        yes(ModelCatalog.select(6*gb,500_000_000L)==null);
        for(ModelCatalog.Candidate c:ModelCatalog.all()){
            yes(c.url.startsWith("https://huggingface.co/")&&!c.url.contains("/main/"));
            yes(c.sha256.matches("[a-f0-9]{64}"));
            yes(ModelCatalog.byId(c.id)==c);
        }
        byte[] good="GGUF-test-model".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(good));
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        ModelVerifier.copy(new ByteArrayInputStream(good),out,good.length,hash,()->false);
        yes(Arrays.equals(good,out.toByteArray()));
        reject(good,good.length+1,hash,()->false);
        reject(good,good.length-1,hash,()->false);
        reject(good,good.length,"0".repeat(64),()->false);
        reject("NOPE-test-model".getBytes(),good.length,hash,()->false);
        reject(good,good.length,hash,()->true);
        System.out.println(checks+" model selection and verification checks passed");
    }
}
