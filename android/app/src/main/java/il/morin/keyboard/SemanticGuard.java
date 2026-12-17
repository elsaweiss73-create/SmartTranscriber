package il.morin.keyboard;

import java.util.*;

/** A semantic model may propose a small edit only; user approval is always required. */
public final class SemanticGuard {
    private SemanticGuard(){}
    public static String validate(String original,String candidate){
        if(original==null||candidate==null)return null;
        String out=candidate.trim();
        if(out.startsWith("<think>")){
            int end=out.indexOf("</think>");if(end<0)return null;out=out.substring(end+8).trim();
        }
        if(out.isEmpty()||out.contains("<")||out.contains(">")||out.contains("```")||out.contains("\uFFFD")||out.length()>1600)return null;
        if(out.length()>Math.max(40,original.length()*1.5)||out.length()<original.length()*.50)return null;
        String[] a=CorrectionEngine.wordsOnly(original).split(" +"),b=CorrectionEngine.wordsOnly(out).split(" +");
        if(a.length>200||b.length>200)return null;
        // Small token edit distance, ignoring punctuation and niqqud. No full-sentence rewrites.
        int[] prev=new int[b.length+1],next=new int[b.length+1];
        for(int j=0;j<=b.length;j++)prev[j]=j;
        for(int i=1;i<=a.length;i++){
            next[0]=i;
            for(int j=1;j<=b.length;j++){
                boolean same=base(a[i-1]).equalsIgnoreCase(base(b[j-1]));
                next[j]=Math.min(Math.min(next[j-1]+1,prev[j]+1),prev[j-1]+(same?0:1));
            }
            int[] t=prev;prev=next;next=t;
        }
        if(prev[b.length]>Math.max(1,(int)Math.ceil(a.length*.30)))return null;
        // Numeric values must remain identical and in order.
        if(!numbers(original).equals(numbers(out)))return null;
        // In Hebrew/mixed dictation, do not introduce, translate or remove Latin words.
        // Preserve explicit negation: an uncertain edit is worse than no edit.
        if(original.matches("(?s).*\\p{IsHebrew}.*")&&!latin(original).equals(latin(out)))return null;
        if(!negations(original).equals(negations(out)))return null;
        return out;
    }
    public static String validateContextual(String original,String candidate,String context){
        String out=validate(original,candidate);
        if(out==null)return null;
        String[] a=CorrectionEngine.wordsOnly(original).split(" +"), b=CorrectionEngine.wordsOnly(out).split(" +");
        // Do not trust an unbounded generative rewrite in the automatic preview.
        // Restrict word substitutions to explicit local context and equal word count.
        if(a.length!=b.length)return null;
        Set<String> known=new HashSet<>();
        for(String w:CorrectionEngine.wordsOnly(context==null?"":context).split(" +"))known.add(base(w).toLowerCase(Locale.ROOT));
        for(int i=0;i<a.length;i++){
            String before=base(a[i]).toLowerCase(Locale.ROOT),after=base(b[i]).toLowerCase(Locale.ROOT);
            if(!before.equals(after)&&(!known.contains(after)||!ContextAlternatives.similar(before,after)))return null;
        }
        // Existing sentence endings came from the recognizer/rule engine. Do not erase
        // them or change a statement to a question merely on the model's guess.
        if(original.matches("(?s).*[.!?…]$")){
            char end=original.charAt(original.length()-1);
            out=out.replaceFirst("[.!?…]+$","")+end;
        }
        return out;
    }
    private static List<String> latin(String s){
        List<String> out=new ArrayList<>();
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("[A-Za-z]+").matcher(s);
        while(m.find())out.add(m.group().toLowerCase(Locale.ROOT));
        return out;
    }
    private static List<String> negations(String s){
        List<String> out=new ArrayList<>();
        for(String w:CorrectionEngine.wordsOnly(s).toLowerCase(Locale.ROOT).split(" +"))
            if(Arrays.asList("לא","אין","בלי","אל","not","no","never","without").contains(base(w)))out.add(base(w));
        return out;
    }
    private static List<String> numbers(String s){
        List<String> out=new ArrayList<>();
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("[+−-]?\\p{N}+(?:[.,:/-]\\p{N}+)*").matcher(s);
        while(m.find())out.add(m.group());return out;
    }
    private static String base(String word){return word.replaceAll("[\\p{M}]","");}
}
