package il.morin.keyboard;

import java.io.*;
import java.util.*;
import java.util.regex.*;

/** On-device, app-scoped statistical model of explicitly accepted dictation.
 * No audio, complete messages, passive keystrokes or arbitrary field history is retained.
 * Only bounded word pairs/triples and confirmed contextual edits are persisted. */
public final class AdaptiveModel {
    private static final int FORMAT=1, MAX_GRAMS=16000, MAX_EDITS=4000;
    private static final String SEP="\u001f";
    private static final Pattern TOK=Pattern.compile("[\\p{L}\\p{M}]+(?:['’׳][\\p{L}\\p{M}]+)?");
    private final LinkedHashMap<String,Integer> grams=new LinkedHashMap<>(16,.75f,true);
    private final LinkedHashMap<String,Integer> edits=new LinkedHashMap<>(16,.75f,true);
    private long accepted=0;

    static List<String> tokens(String text){
        List<String> out=new ArrayList<>();
        Matcher m=TOK.matcher(text==null?"":text);
        while(m.find()&&out.size()<700) {
            String w=m.group(); if(w.length()<=64)out.add(w);
        }
        return out;
    }
    // Never persist material likely to be a code, address, credential, or other identifier.
    // This is a secondary guard; private input fields are excluded by the IME itself.
    static boolean eligible(String text){
        if(text==null||text.length()>4000||text.length()<2)return false;
        String lower=text.toLowerCase(Locale.ROOT);
        return !Pattern.compile("[\\p{N}@/\\\\]").matcher(text).find()
            && !lower.matches("(?s).*(password|passcode|api.?key|secret.?key|token|סיסמ[הא]|קוד אימות|כרטיס אשראי|תעודת זהות).*");
    }
    private static String key(String... parts){return String.join(SEP,parts);}
    private static void bump(LinkedHashMap<String,Integer> map,String k,int max){
        map.put(k,Math.min(1000,map.getOrDefault(k,0)+1));
        while(map.size()>max){Iterator<String> i=map.keySet().iterator();i.next();i.remove();}
    }
    private static int count(Map<String,Integer> map,String k){return map.getOrDefault(k,0);}
    private static String normalize(String w){return w.toLowerCase(Locale.ROOT);}
    private static String scope(String s){return s==null||s.isEmpty()||s.length()>200||s.indexOf(SEP)>=0?null:s;}
    private static String gram(String scope,List<String> ws,int start,int len){
        StringBuilder b=new StringBuilder(scope);
        for(int i=start;i<start+len;i++)b.append(SEP).append(normalize(ws.get(i)));
        return b.toString();
    }
    public synchronized boolean observe(String app,String approved,String beforeEdit,boolean userEdited){
        app=scope(app);
        if(app==null||!eligible(approved))return false;
        List<String> ws=tokens(approved);
        if(ws.size()<2)return false;
        accepted++;
        // Count each unique gram at most once per accepted dictation.
        Set<String> seen=new HashSet<>();
        for(int n=2;n<=3;n++)for(int i=0;i+n<=ws.size();i++){
            String k=gram(app,ws,i,n);if(seen.add(k))bump(grams,k,MAX_GRAMS);
        }
        if(userEdited&&eligible(beforeEdit))learnEdit(app,tokens(beforeEdit),ws);
        return true;
    }
    private void learnEdit(String app,List<String> from,List<String> to){
        int p=0;
        while(p<Math.min(from.size(),to.size())&&from.get(p).equals(to.get(p)))p++;
        int a=from.size(),b=to.size();
        while(a>p&&b>p&&from.get(a-1).equals(to.get(b-1))){a--;b--;}
        if(a==p||b==p||a-p>3||b-p>3)return;
        String old=String.join(" ",from.subList(p,a)), next=String.join(" ",to.subList(p,b));
        if(old.equals(next)||old.length()>80||next.length()>80)return;
        String left=p==0?"":from.get(p-1),right=a==from.size()?"":from.get(a);
        if(left.isEmpty()&&right.isEmpty())return;
        bump(edits,key(app,left,old,right,next),MAX_EDITS);
    }
    /** Repeated confirmations must agree, and neighbors must match exactly. */
    public synchronized String correct(String app,String text){
        app=scope(app);if(app==null||!eligible(text))return text;
        List<String> words=new ArrayList<>();List<Integer> starts=new ArrayList<>(),ends=new ArrayList<>();
        Matcher m=TOK.matcher(text);
        while(m.find()&&words.size()<700){words.add(m.group());starts.add(m.start());ends.add(m.end());}
        // Index alternatives once, using iteration rather than mutating the access-order map.
        Map<String,Map<String,Integer>> index=new HashMap<>();
        String prefix=app+SEP;
        for(Map.Entry<String,Integer> e:edits.entrySet()){
            if(!e.getKey().startsWith(prefix))continue;
            String[] parts=e.getKey().split(SEP,-1);if(parts.length!=5)continue;
            String k=key(parts[1],parts[2],parts[3]);
            index.computeIfAbsent(k,x->new HashMap<>()).put(parts[4],e.getValue());
        }
        if(index.isEmpty())return text;
        StringBuilder result=new StringBuilder();int emitted=0;
        for(int p=0;p<words.size();p++){
            String winner=null;int winnerEnd=0;
            for(int n=Math.min(3,words.size()-p);n>=1;n--){
                int end=p+n;
                String phrase=String.join(" ",words.subList(p,end));
                // Don't remove punctuation inside the replaced phrase or cross sentence boundaries.
                if(!text.substring(starts.get(p),ends.get(end-1)).equals(phrase))continue;
                String left=p==0?"":words.get(p-1),right=end==words.size()?"":words.get(end);
                Map<String,Integer> choices=index.get(key(left,phrase,right));
                if(choices==null)continue;
                // Evidence of intentional use of the original context prevents an ambiguous change.
                if(!left.isEmpty()&&!right.isEmpty()&&n==1&&count(grams,gram(app,words,p-1,3))>=2)continue;
                int total=0,best=0;String target=null;
                for(Map.Entry<String,Integer> choice:choices.entrySet()){
                    int c=choice.getValue();total+=c;if(c>best){best=c;target=choice.getKey();}
                }
                if(best>=2&&best*4>=total*3&&best>total-best){
                    winner=target;winnerEnd=end;break;
                }
            }
            if(winner!=null){
                result.append(text,emitted,starts.get(p)).append(winner);
                emitted=ends.get(winnerEnd-1);p=winnerEnd-1;
            }
        }
        return result.append(text.substring(emitted)).toString();
    }
    /** Conservative reranking of a real ASR N-best list, never generating a new sentence. */
    public synchronized String chooseAlternative(String app,List<String> alternatives,float[] confidence){
        if(alternatives==null||alternatives.isEmpty())return "";
        String top=alternatives.get(0);app=scope(app);
        if(app==null||!eligible(top))return top;
        List<String> first=tokens(top);if(first.size()<3)return top;
        String best=top;int gain=0;
        for(int k=1;k<Math.min(5,alternatives.size());k++){
            String candidate=alternatives.get(k);if(!eligible(candidate))continue;
            if(confidence!=null&&confidence.length>k&&confidence[0]>=0&&confidence[k]>=0&&confidence[0]-confidence[k]>.15f)continue;
            List<String> alt=tokens(candidate);if(alt.size()!=first.size())continue;
            int p=-1,differences=0;
            for(int i=0;i<first.size();i++)if(!first.get(i).equals(alt.get(i))){differences++;p=i;}
            if(differences!=1)continue;
            int delta=0,evidence=0;
            for(int n=2;n<=3;n++)for(int i=Math.max(0,p-n+1);i<=p&&i+n<=alt.size();i++){
                int yes=count(grams,gram(app,alt,i,n)),no=count(grams,gram(app,first,i,n));
                if(yes>=2)evidence++;
                delta+=Math.min(5,yes)-Math.min(5,no);
            }
            if(evidence>=2&&delta>=5&&delta>gain){gain=delta;best=candidate;}
        }
        return best;
    }
    public synchronized long acceptedCount(){return accepted;}
    public synchronized int gramCount(){return grams.size();}
    public synchronized int editCount(){return edits.size();}
    public synchronized byte[] encode() throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(bytes)){
            out.writeInt(FORMAT);out.writeLong(accepted);writeMap(out,grams);writeMap(out,edits);
        }
        return bytes.toByteArray();
    }
    private static void writeMap(DataOutputStream out,Map<String,Integer> map)throws IOException{
        out.writeInt(map.size());for(Map.Entry<String,Integer> e:map.entrySet()){out.writeUTF(e.getKey());out.writeInt(e.getValue());}
    }
    public static AdaptiveModel decode(byte[] bytes)throws IOException {
        AdaptiveModel model=new AdaptiveModel();
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            if(in.readInt()!=FORMAT)throw new IOException("Unsupported model format");
            model.accepted=in.readLong();if(model.accepted<0)throw new IOException("Invalid count");
            readMap(in,model.grams,MAX_GRAMS);readMap(in,model.edits,MAX_EDITS);
            if(in.read()!=-1)throw new IOException("Trailing model data");
        }
        return model;
    }
    private static void readMap(DataInputStream in,Map<String,Integer> map,int limit)throws IOException{
        int size=in.readInt();if(size<0||size>limit)throw new IOException("Invalid model size");
        for(int i=0;i<size;i++){String k=in.readUTF();int n=in.readInt();if(n<=0||n>1000||k.length()>600)throw new IOException("Invalid entry");map.put(k,n);}
    }
}
