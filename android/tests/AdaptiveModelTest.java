package il.morin.keyboard;
import java.util.*;
import java.io.*;

public final class AdaptiveModelTest {
    private static int checks;
    private static void eq(Object a,Object b){checks++;if(!Objects.equals(a,b))throw new AssertionError("Expected: "+b+"; got: "+a);}
    private static void yes(boolean value){eq(value,true);}
    private static void learn(AdaptiveModel m,String a,String wrong,String right){
        yes(m.observe(a,right,wrong,true));
    }
    public static void main(String[] args)throws Exception{
        String app="example.chat",other="example.other";
        AdaptiveModel m=new AdaptiveModel();
        String wrong="תפתח לי תאורן חדש", right="תפתח לי תאורון חדש";
        eq(m.correct(app,wrong),wrong);
        learn(m,app,wrong,right);
        eq(m.correct(app,wrong),wrong); // one observation is insufficient
        learn(m,app,wrong,right);
        eq(m.correct(app,wrong),right);
        eq(m.correct(other,wrong),wrong);
        eq(m.correct(app,"ראיתי תאורן חדש"),"ראיתי תאורן חדש");
        eq(m.correct(app,"תפתח לי תאורן חדש!"),right+"!");
        eq(m.acceptedCount(),2L);
        AdaptiveModel restored=AdaptiveModel.decode(m.encode());
        eq(restored.correct(app,wrong),right);
        eq(restored.acceptedCount(),2L);eq(restored.gramCount(),m.gramCount());
        yes(restored.observe(app,wrong,"",false));
        yes(restored.observe(app,wrong,"",false));
        eq(restored.correct(app,wrong),wrong); // legitimate competing usage
        AdaptiveModel alt=new AdaptiveModel();
        eq(alt.chooseAlternative(app,List.of(wrong,right),null),wrong);
        for(int i=0;i<3;i++)yes(alt.observe(app,right,"",false));
        eq(alt.chooseAlternative(app,List.of(wrong,right),new float[]{.7f,.65f}),right);
        eq(alt.chooseAlternative(app,List.of(wrong,right),new float[]{.9f,.5f}),wrong);
        eq(alt.chooseAlternative(other,List.of(wrong,right),null),wrong);
        eq(alt.chooseAlternative(app,List.of("אני אוהב שירים","תפתח לי תאורון חדש"),null),"אני אוהב שירים");
        eq(alt.observe(app,"הקוד שלי 123456","",false),false);
        eq(alt.observe(app,"my password is example","",false),false);
        eq(alt.observe(app,"כתובת avi@example.com","",false),false);
        eq(alt.observe(app,"אישור סיסמה עכשיו","",false),false);
        eq(alt.observe(app,"","",false),false);
        eq(alt.observe(app,"מילה","",false),false);
        eq(alt.observe(app,"אישור שהוכנס","",false),true);
        // A niqqud correction is contextual rather than blindly applied globally.
        AdaptiveModel niq=new AdaptiveModel();
        for(int i=0;i<2;i++)learn(niq,app,"בוקר טוב מורין יקירה","בוקר טוב מוֹרִין יקירה");
        eq(niq.correct(app,"בוקר טוב מורין יקירה"),"בוקר טוב מוֹרִין יקירה");
        eq(niq.correct(app,"דיברתי על מורין היום"),"דיברתי על מורין היום");
        AdaptiveModel conflict=new AdaptiveModel();
        for(int i=0;i<2;i++)learn(conflict,app,"אני צריך כלי חדש","אני צריך כיסא חדש");
        for(int i=0;i<2;i++)learn(conflict,app,"אני צריך כלי חדש","אני צריך כבל חדש");
        eq(conflict.correct(app,"אני צריך כלי חדש"),"אני צריך כלי חדש");
        // Avoid replacement across punctuation and keep complete transcripts out of storage.
        AdaptiveModel pair=new AdaptiveModel();
        for(int i=0;i<2;i++)learn(pair,app,"אני רואה בית ספר חדש","אני רואה גן ילדים חדש");
        eq(pair.correct(app,"אני רואה בית, ספר חדש"),"אני רואה בית, ספר חדש");
        yes(!new String(pair.encode(),java.nio.charset.StandardCharsets.UTF_8).contains("אני רואה גן ילדים חדש"));
        byte[] malformed=alt.encode();malformed[3]=99;
        try{AdaptiveModel.decode(malformed);throw new AssertionError("Invalid format accepted");}catch(IOException expected){checks++;}
        System.out.println(checks+" adaptive language-model checks passed");
    }
}
