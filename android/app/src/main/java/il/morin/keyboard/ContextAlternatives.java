package il.morin.keyboard;

import java.util.*;

/** Small, bounded list of possible recognition confusions from already-consented context.
 * No change is applied here. Ambiguous choices are left to the model and user. */
public final class ContextAlternatives {
    private ContextAlternatives(){}
    static String plain(String w){return w.replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
    static boolean similar(String a,String b){
        a=plain(a);b=plain(b);
        if(a.equals(b)||a.length()<4||b.length()<4||Math.abs(a.length()-b.length())>1)return false;
        if(!a.matches("[\\p{IsHebrew}]+")||!b.matches("[\\p{IsHebrew}]+")||!a.substring(0,2).equals(b.substring(0,2)))return false;
        int i=0,j=0,edits=0;
        while(i<a.length()&&j<b.length()){
            if(a.charAt(i)==b.charAt(j)){i++;j++;continue;}
            if(++edits>1)return false;
            if(a.length()>=b.length())i++;
            if(b.length()>=a.length())j++;
        }
        return edits+(a.length()-i)+(b.length()-j)==1;
    }
    public static List<String> pairs(String text,String hint){
        if(hint==null||hint.trim().isEmpty())return Collections.emptyList();
        Set<String> known=new LinkedHashSet<>(Arrays.asList(CorrectionEngine.wordsOnly(hint).split(" +")));
        List<String> pairs=new ArrayList<>();
        for(String word:CorrectionEngine.wordsOnly(text).split(" +")){
            if(known.contains(word))continue;
            String only=null;boolean ambiguous=false;
            for(String candidate:known)if(similar(word,candidate)){
                if(only!=null&&!plain(only).equals(plain(candidate))){ambiguous=true;break;}
                only=candidate;
            }
            if(only!=null&&!ambiguous&&!pairs.contains(word+" -> "+only))pairs.add(word+" -> "+only);
            if(pairs.size()==4)break;
        }
        return pairs;
    }
}
