package il.morin.keyboard;
import java.util.*;

public final class CorrectionEngineTest {
    private static void eq(String a,String b){if(!a.equals(b))throw new AssertionError("Expected: "+b+"; got: "+a);}
    private static String fix(String s,String p,String c,List<CorrectionEngine.Rule> rules,boolean punctuation,boolean niqqud){
        return CorrectionEngine.correct(s,p,c,rules,punctuation,niqqud).text;
    }
    public static void main(String[] args){
        List<CorrectionEngine.Rule> empty=Collections.emptyList();
        eq(fix("מורים תני לי תשובה","com.openai.chatgpt","",empty,true,false),"מורין תני לי תשובה.");
        eq(fix("מורים רבים הגיעו לבית הספר","com.openai.chatgpt","",empty,true,false),"מורים רבים הגיעו לבית הספר.");
        eq(fix("אני כרגע גרושה לתחת","com.openai.chatgpt","עלות של API",empty,true,false),"אני כרגע גרוש על התחת.");
        eq(fix("מוריד קיבורד היא מקלדת","com.whatsapp","",empty,true,false),"Morin Keyboard היא מקלדת.");
        eq(fix("מה נשמע מורין","com.openai.chatgpt","",empty,true,true),"מה נשמע מוֹרִין?");
        eq(fix("שלום","com.whatsapp","",empty,false,false),"שלום");
        List<CorrectionEngine.Rule> rules=Arrays.asList(new CorrectionEngine.Rule("לולה","לוּלָה"),new CorrectionEngine.Rule("עומר","עֹמֶר"));
        eq(fix("לולה ועומר עומר","com.whatsapp","",rules,true,false),"לוּלָה ועומר עֹמֶר.");
        eq(fix("מילון כלב כלבים","com.whatsapp","",List.of(new CorrectionEngine.Rule("כלב","חתול")),false,false),"מילון חתול כלבים");
        eq(fix("א ב","com.whatsapp","",List.of(new CorrectionEngine.Rule("א","ב"),new CorrectionEngine.Rule("ב","ג")),false,false),"ב ג");
        eq(CorrectionEngine.applyPause("אני רוצה לומר דבר חשוב אחר כך אסביר","אני רוצה לומר דבר חשוב",true),"אני רוצה לומר דבר חשוב. אחר כך אסביר");
        eq(CorrectionEngine.applyPause("אני רוצה ללכת עכשיו","אני רוצה לישון",true),"אני רוצה ללכת עכשיו");
        eq(CorrectionEngine.applyPause("אבי תקשיב עכשיו אסביר","אבי תקשיב",false),"אבי תקשיב, עכשיו אסביר");
        eq(CorrectionEngine.applyPause("אני רוצה את המקלדת","אני רוצה את",false),"אני רוצה את המקלדת");
        CorrectionEngine.Rule r=CorrectionEngine.inferSingleEdit("מורים מה דעתך על זה","מורין מה דעתך על זה");
        if(r==null)throw new AssertionError("Expected an explicit correction");eq(r.from,"מורים");eq(r.to,"מורין");
        if(CorrectionEngine.inferSingleEdit("יש","יש לי")==null){}else throw new AssertionError("Don't guess insertion-only rule");
        System.out.println("15 local correction and punctuation checks passed");
    }
}
