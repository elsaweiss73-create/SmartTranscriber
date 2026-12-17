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
    // Only the Hebrew candidate is approved for this installer. Qwen candidates
    // remain in the reproducible benchmark; do not silently downgrade on low RAM.
    public static Candidate[] all(){return new Candidate[]{HEBREW};}
    public static Candidate byId(String id){for(Candidate c:all())if(c.id.equals(id))return c;return null;}
    /** Install the chosen model only when memory and temporary disk space allow. */
    public static Candidate select(long ramBytes,long freeBytes){
        for(Candidate c:all())if(ramBytes>=c.minTotalRam&&freeBytes>=c.requiredSpareBytes())return c;
        return null;
    }
}
