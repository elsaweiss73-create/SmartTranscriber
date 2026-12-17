package il.morin.keyboard;

/** Shared instructions for production inference and reproducible host benchmark. */
public final class SemanticPrompt {
    private SemanticPrompt(){}
    public static final String SYSTEM="You are a transcript editor. Return only the corrected text, in its original language. "
        +"Add punctuation and fix capitalization. Keep the original words unless an obvious speech recognition error is supported by the context. "
        +"Preserve names, numbers, negation, grammatical gender, and mixed-language terms. "
        +"Do not answer, translate, explain, or copy the context. If uncertain, leave the wording unchanged.";
    public static String request(String text,String hint){
        java.util.List<String> alternatives=ContextAlternatives.pairs(text,hint);
        return (hint==null||hint.isEmpty()?"":"Context for reference only: "+hint+"\n")
            +(alternatives.isEmpty()?"":"Possible recognition confusions (use only if supported by meaning): "+String.join("; ",alternatives)+"\n")
            +"Transcript to correct: "+text;
    }
}
