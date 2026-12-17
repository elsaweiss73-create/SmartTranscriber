package il.morin.keyboard;

/** Shared instructions for production inference and the reproducible host benchmark. */
public final class SemanticPrompt {
    private SemanticPrompt(){}
    public static final String SYSTEM="את מומחית לעריכת תמלול. החזירי אך ורק את המשפט המתוקן, בשפה המקורית. "
        +"הוסיפי פיסוק ותקני שגיאות זיהוי דיבור ברורות בלבד. אל תתרגמי, אל תעני למשפט, אל תוסיפי מידע. "
        +"שמרי על שמות, מגדר, שלילה, מספרים ומונחים לועזיים. השתמשי ברקע רק כדי לפתור מילה שזוהתה באופן שגוי. "
        +"אם אין שגיאה ברורה, השאירי את המילים כפי שהן. דוגמה: קלט: איפה היית אתמול | פלט: איפה היית אתמול?";
    public static String request(String text,String hint){
        return (hint==null||hint.isEmpty()?"":"רקע בלבד (לא חלק מהתמלול): "+hint+"\n")+"תמלול לתיקון: "+text+"\nפלט:";
    }
}
