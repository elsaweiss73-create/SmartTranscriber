package il.morin.keyboard;
import java.util.Objects;
public class SemanticGuardTest {
    static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError("Expected "+b+" got "+a);}
    public static void main(String[] args){
        eq(SemanticGuard.validate("אני רוצה ללכת הביתה","אני רוצה ללכת הביתה."),"אני רוצה ללכת הביתה.");
        eq(SemanticGuard.validate("תכתוב לי תאורן חדש","תכתוב לי תאורון חדש"),"תכתוב לי תאורון חדש");
        eq(SemanticGuard.validate("יש לי 25 שקל","יש לי 50 שקל"),null);
        eq(SemanticGuard.validate("המספרים 12 34 נשמרו","המספרים 1234 נשמרו"),null);
        eq(SemanticGuard.validate("המחיר 2.50 שקל","המחיר 250 שקל"),null);
        eq(SemanticGuard.validate("אני רוצה להגיע הביתה","אין לי שום כוונה לשתף פעולה"),null);
        eq(SemanticGuard.validate("שלום מורין","<think>internal</think>שלום מוֹרִין"),"שלום מוֹרִין");
        eq(SemanticGuard.validate("שלום מורין","<think>incomplete"),null);
        eq(SemanticGuard.validate("שלום מורין","```שלום מורין```"),null);
        eq(SemanticGuard.validate("מה שלומך היום","מה שלומך today?"),null);
        eq(SemanticGuard.validate("אני לא רוצה ללכת","אני רוצה ללכת"),null);
        eq(SemanticGuard.validate("פתחי את GitHub","פתחי את GitLab"),null);
        eq(SemanticGuard.validate("פתחי את GitHub","פתחי את GitHub."),"פתחי את GitHub.");
        eq(SemanticGuard.validateContextual("שלחי את הקובץ","שלח את הקובץ.",""),null);
        eq(SemanticGuard.validateContextual("הילד ספר את הכוכבים","הילד סיפר את הכוכבים.","ספר משמש כפעולה"),null);
        eq(SemanticGuard.validateContextual("מורים תני לי תשובה","מורין, תני לי תשובה.","השיחה עם מורין"),"מורין, תני לי תשובה.");
        eq(SemanticGuard.validateContextual("אני רוצה ללכת","אני רוצה.",""),null);
        eq(SemanticGuard.validateContextual("מה שלומך היום","מה שלומך היום?",""),"מה שלומך היום?");
        eq(SemanticGuard.validateContextual("מורים תני לי תשובה.","מורין, תני לי תשובה","השיחה עם מורין"),"מורין, תני לי תשובה.");
        eq(SemanticGuard.validateContextual("מורים הגיעו לבית הספר.","מורים הגיעו לבית הספר?",""),"מורים הגיעו לבית הספר.");
        eq(ContextAlternatives.pairs("תפתחי לי תאורן חדש","המונח הוא תאורון"),java.util.List.of("תאורן -> תאורון"));
        eq(ContextAlternatives.pairs("מורים הגיעו לבית הספר","מורים ומורין"),java.util.List.of());
        eq(ContextAlternatives.pairs("תאורן","תאורון תאורר"),java.util.List.of());
        System.out.println("23 semantic-output and contextual-candidate checks passed");
    }
}
