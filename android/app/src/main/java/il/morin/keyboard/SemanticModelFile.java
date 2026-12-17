package il.morin.keyboard;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.util.concurrent.*;

final class SemanticModelFile {
    static final long MAX=1900L*1024*1024;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private SemanticModelFile(){}
    static File file(Context c){return new File(c.getNoBackupFilesDir(),"semantic.gguf");}
    static boolean available(Context c){File f=file(c);return f.isFile()&&f.length()>1024*1024&&f.length()<MAX;}
    interface Result{void done(String message);}
    static void importFile(Context context,Uri uri,Result cb){
        Context c=context.getApplicationContext();
        worker.execute(()->{
            File target=file(c),tmp=new File(target.getParentFile(),"semantic-import.tmp");
            String status="ייבוא המודל נכשל";
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
                if(in==null)throw new IOException();
                byte[] magic=new byte[4];
                new DataInputStream(in).readFully(magic);
                if(magic[0]!='G'||magic[1]!='G'||magic[2]!='U'||magic[3]!='F')throw new IOException("Not GGUF");
                out.write(magic);long size=4;byte[] buf=new byte[1024*1024];int n;
                while((n=in.read(buf))!=-1){
                    size+=n;if(size>=MAX||target.getParentFile().getUsableSpace()<64L*1024*1024)throw new IOException("Model too large");
                    out.write(buf,0,n);
                }
                if(size<1024*1024)throw new IOException("Model incomplete");
                out.getFD().sync();
                if(!tmp.renameTo(target))throw new IOException("Rename failed");
                status="מודל GGUF מקומי יובא. הפעלת הניסיון אפשרית במקלדת.";
            }catch(Exception ignored){}finally{if(tmp.exists())tmp.delete();cb.done(status);}
        });
    }
    static void delete(Context c,Result cb){worker.execute(()->cb.done(!file(c).exists()||file(c).delete()?"המודל הוסר":"מחיקת המודל נכשלה"));}
}
