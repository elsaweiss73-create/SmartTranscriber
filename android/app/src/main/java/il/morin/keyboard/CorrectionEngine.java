package il.morin.keyboard;

import java.util.*;
import java.util.regex.*;

/** Local rules and explicit user corrections; no language model or network calls. */
public final class CorrectionEngine {
    private static final String BOUNDARY = "[\\p{L}\\p{N}\\p{M}_]";
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}\\p{M}]+(?:['’׳][\\p{L}\\p{N}\\p{M}]+)?");
    private static final Pattern FINISH = Pattern.compile("[.!?…:;]$");
    private CorrectionEngine() {}

    public static final class Result {
        public final String text;
        public final List<String> changes;
        Result(String text, List<String> changes) { this.text=text; this.changes=Collections.unmodifiableList(changes); }
    }
    public static final class Rule {
        public final String from, to;
        public Rule(String from, String to) { this.from=from; this.to=to; }
    }

    public static String wordsOnly(String text) {
        StringBuilder b = new StringBuilder();
        Matcher m = WORD.matcher(text == null ? "" : text);
        while (m.find()) { if (b.length()>0) b.append(' '); b.append(m.group()); }
        return b.toString();
    }

    private static String whole(String s,String from,String to) {
        if (from.isEmpty() || from.equals(to)) return s;
        return Pattern.compile("(?<!"+BOUNDARY+")"+Pattern.quote(from)+"(?!"+BOUNDARY+")",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(s).replaceAll(Matcher.quoteReplacement(to));
    }
    private static String change(String s,String from,String to,List<String> changes) {
        String out=whole(s,from,to);
        if (!out.equals(s)) changes.add(from+" ← "+to);
        return out;
    }
    private static boolean contains(String s,String... values) {
        for(String v:values) if(s.contains(v)) return true;
        return false;
    }

    public static Result correct(String raw,String packageName,String surrounding,List<Rule> personal,
                                 boolean punctuation, boolean nameNiqqud) {
        String s=raw==null?"":raw.trim();
        List<String> changes=new ArrayList<>();
        String pkg=packageName==null?"":packageName.toLowerCase(Locale.ROOT);
        String context=(surrounding==null?"":surrounding)+" "+s;
        // Phrases that identify the project, not general ambiguous Hebrew words.
        for(String variant: new String[]{"מורין קיבורד","מורין קירבורד","מוריד קיבורד","מוריד קירבורד","מורין קייבורד","מורינסקי בורד"})
            s=change(s,variant,"Morin Keyboard",changes);
        if (contains(context,"כסף","גרוש","תשלום","הוצאות","עלות","API","מנוי")) {
            s=change(s,"גרושה לתחת","גרוש על התחת",changes);
        }
        // Only a name in a direct address, not occurrences referring to teachers.
        if (pkg.contains("openai") || pkg.contains("chatgpt") || contains(context,"מורין","Morin","מוריד קיבורד")) {
            if (!contains(s,"מורים בבית","מורים ותלמידים","מורים רבים","מורים בבית הספר")) {
                String pattern="(?<!"+BOUNDARY+")(מורים|מוריד|מורין)(?!"+BOUNDARY+")(?=\\s*[,،]?\\s*(?:תני|תראי|תבדקי|תקראי|תזכרי|תחשבי|תעזרי|תעשי|בואי|את|שלום|למה|מה נשמע|בבקשה))";
                String next=s.replaceAll(pattern,"מורין");
                if(!next.equals(s))changes.add("שם בפנייה ישירה: מורין");
                s=next;
            }
        }
        // Explicit corrections are highest priority. Apply only one longest matching rule
        // at each position, never cascade one learned correction into another.
        Map<String,String> distinct=new LinkedHashMap<>();
        for(Rule r:personal) if(r.from!=null&&r.to!=null&&!r.from.isEmpty()&&!r.from.equals(r.to))
            distinct.putIfAbsent(r.from,r.to);
        List<String> keys=new ArrayList<>(distinct.keySet());
        keys.sort((a,b)->Integer.compare(b.length(),a.length()));
        if(!keys.isEmpty()){
            StringBuilder options=new StringBuilder();
            for(String k:keys){if(options.length()>0) options.append('|');options.append(Pattern.quote(k));}
            Matcher matches=Pattern.compile("(?<!"+BOUNDARY+")(?:"+options+")(?!"+BOUNDARY+")").matcher(s);
            StringBuffer rebuilt=new StringBuffer();
            while(matches.find()){
                String before=matches.group(), after=distinct.get(before);
                changes.add(before+" ← "+after);
                matches.appendReplacement(rebuilt,Matcher.quoteReplacement(after));
            }
            matches.appendTail(rebuilt);
            s=rebuilt.toString();
        }
        if (nameNiqqud) s=change(s,"מורין","מוֹרִין",changes);
        if(punctuation&&!s.isEmpty()){
            s=s.replaceAll("[ \\t]+([,.;:!?])","$1").replaceAll("([,;!?])(?=[\\p{L}])","$1 ");
            // A softly conservative ending. Avoid mistaking an unfinished conjunction for a sentence.
            if(!FINISH.matcher(s).find() && !s.endsWith(",") && !s.endsWith(" ו") &&
                    !s.endsWith(" אבל") && !s.endsWith(" כי") && !s.endsWith(" או")) {
                if (s.matches("(?i)^(האם|איך|למה|מתי|איפה|כמה|מי|מדוע|מה|can|why|how|when|where|what|who)\\s+.*") &&
                        !s.contains("\n")) s+="?";
                else s+=".";
            }
        }
        return new Result(s,new ArrayList<>(new LinkedHashSet<>(changes)));
    }

    /** Apply a pause ONLY if a partial result is an exact word-prefix of the final utterance. */
    public static String applyPause(String text,String partial,boolean longPause) {
        String prefix=wordsOnly(partial);
        if(prefix.isEmpty())return text;
        String[] tokens=prefix.split(" ");
        Matcher m=WORD.matcher(text);
        int end=-1;
        for(String token:tokens) {
            if(!m.find()||!m.group().equalsIgnoreCase(token)) return text;
            end=m.end();
        }
        if(end<0||!m.find()||end>=text.length()) return text;
        String between=text.substring(end,m.start());
        if(!between.trim().isEmpty())return text;
        if(longPause&&tokens.length<3)return text;
        if(tokens.length<2||contains(" ו אבל כי או ש את של על ל עם רוצה צריך צריכה יכול יכולה and or the a to "," "+tokens[tokens.length-1]+" "))return text;
        return text.substring(0,end)+(longPause?".":",")+" "+text.substring(m.start());
    }

    /** Learn one small replacement from an explicitly selected, user-corrected transcript. */
    public static Rule inferSingleEdit(String original,String edited) {
        String a=original==null?"":original.trim(), b=edited==null?"":edited.trim();
        if(a.equals(b)||a.isEmpty()||b.isEmpty())return null;
        String[] x=a.split("\\s+"), y=b.split("\\s+");
        int first=0;while(first<Math.min(x.length,y.length)&&x[first].equals(y[first]))first++;
        int i=x.length,j=y.length;
        while(i>first&&j>first&&x[i-1].equals(y[j-1])){i--;j--;}
        if(i==first||j==first||i-first>5||j-first>5)return null;
        String from=String.join(" ",Arrays.copyOfRange(x,first,i)), to=String.join(" ",Arrays.copyOfRange(y,first,j));
        if(from.length()>80||to.length()>80||from.equals(to))return null;
        return new Rule(from,to);
    }
}
