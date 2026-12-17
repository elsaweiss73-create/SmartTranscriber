package il.morin.keyboard;

/** Pinned, free, public model artifacts. Ids are path-safe constants, never user supplied. */
public final class ModelCatalog {
    public static final class Candidate {
        public final String id,name,url,sha256;
        public final long bytes,minTotalRam;
        Candidate(String id,String name,String repo,String revision,String file,String sha256,long bytes,long minTotalRam){
            this.id=id;this.name=name;this.url="https://huggingface.co/"+repo+"/resolve/"+revision+"/"+file;
            this.sha256=sha256;this.bytes=bytes;this.minTotalRam=minTotalRam;
        }
        public long requiredSpareBytes(){return 2L*bytes+128L*1024*1024;}
    }
    private static final long MIB=1024L*1024;
    public static final Candidate HEBREW=new Candidate("dictalm-hebrew","DictaLM 3.0 1.7B Instruct (עברית)",
        "EMD123/DictaLM-3.0-1.7B-Instruct-Q4_K_M-GGUF","2f41ecf9bdeb2d75ff4dd85266970402c59c14d8",
        "dictalm-3.0-1.7b-instruct-q4_k_m.gguf","68998faec0aee53a93ba116dd0a89e9857092a3e693578aff52502148a3d6707",
        1107404704L,3400L*MIB);
    public static final Candidate LIGHT=new Candidate("qwen-light","Qwen3 0.6B (קל)",
        "ggml-org/Qwen3-0.6B-GGUF","afe8ad3577aa22500b3cd1c880f153b3b0e1cae8",
        "Qwen3-0.6B-Q4_0.gguf","da2572f16c06133561ce56accaa822216f2391ef4d37fba427801cd6736417d4",
        428970080L,1800L*MIB);
    public static Candidate[] all(){return new Candidate[]{HEBREW,LIGHT};}
    public static Candidate byId(String id){for(Candidate c:all())if(c.id.equals(id))return c;return null;}
    /** Hebrew quality is preferred when memory and temporary disk space allow. */
    public static Candidate select(long ramBytes,long freeBytes){
        for(Candidate c:all())if(ramBytes>=c.minTotalRam&&freeBytes>=c.requiredSpareBytes())return c;
        return null;
    }
}
