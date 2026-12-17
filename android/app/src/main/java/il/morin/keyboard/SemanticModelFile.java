package il.morin.keyboard;

import android.content.Context;
import java.io.File;

/** Only catalog weights, verified before an atomic move, are selected for inference. */
final class SemanticModelFile {
    private SemanticModelFile(){}
    static File installedPath(Context c,ModelCatalog.Candidate candidate){return new File(c.getNoBackupFilesDir(),"semantic-"+candidate.id+".gguf");}
    static ModelCatalog.Candidate installed(Context c){
        for(ModelCatalog.Candidate candidate:ModelCatalog.all()){
            File f=installedPath(c,candidate);
            if(f.isFile()&&f.length()==candidate.bytes)return candidate;
        }
        return null;
    }
    static File file(Context c){
        ModelCatalog.Candidate found=installed(c);
        return found==null?new File(c.getNoBackupFilesDir(),"semantic-model-not-installed"):installedPath(c,found);
    }
    static boolean available(Context c){return installed(c)!=null;}
}
