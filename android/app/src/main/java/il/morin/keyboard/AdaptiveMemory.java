package il.morin.keyboard;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** A single local encrypted model. Disk and Keystore operations run off the IME thread.
 * Failure preserves the previous file and disables learning until explicitly cleared. */
final class AdaptiveMemory {
    private static final String ALIAS="morin_keyboard_adaptive_v1";
    private static final int MAX_FILE=24*1024*1024;
    private static AdaptiveMemory instance;
    static synchronized AdaptiveMemory get(Context c){
        if(instance==null)instance=new AdaptiveMemory(c.getApplicationContext());return instance;
    }
    private final Context context;
    private final AtomicFile file;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile AdaptiveModel model;
    private volatile String state="טוען את הזיכרון המקומי";
    private volatile boolean clearing;
    private AdaptiveMemory(Context c){
        context=c;file=new AtomicFile(new File(c.getNoBackupFilesDir(),"adaptive-v1.bin"));
        worker.execute(this::load);
    }
    private boolean enabled(){return context.getSharedPreferences("morin_keyboard",Context.MODE_PRIVATE).getBoolean("adaptive_learning",false);}
    private SecretKey key() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return g.generateKey();
    }
    private void load(){
        try {
            byte[] encrypted;
            try(FileInputStream in=file.openRead()){
                if(in.getChannel().size()>MAX_FILE)throw new IOException("Oversized model");
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))!=-1){if(out.size()+n>MAX_FILE)throw new IOException("Oversized model");out.write(buf,0,n);}
                encrypted=out.toByteArray();
            }catch(FileNotFoundException e){
                if(file.getBaseFile().exists())throw e;
                model=new AdaptiveModel();state="";return;
            }
            if(encrypted.length<29)throw new IOException("Invalid model");
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Arrays.copyOfRange(encrypted,0,12)));
            model=AdaptiveModel.decode(cipher.doFinal(Arrays.copyOfRange(encrypted,12,encrypted.length)));state="";
        }catch(Exception e){model=null;state="הזיכרון המוצפן אינו נגיש; לא נדרס";}
    }
    private void save(AdaptiveModel next)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key());
        byte[] iv=cipher.getIV(),payload=cipher.doFinal(next.encode());
        if(iv.length!=12||payload.length+iv.length>MAX_FILE)throw new IOException("Model limits");
        FileOutputStream out=null;
        try{out=file.startWrite();out.write(iv);out.write(payload);file.finishWrite(out);}
        catch(Exception e){if(out!=null)file.failWrite(out);throw e;}
    }
    void observe(String app,String accepted,String beforeEdit,boolean edited){
        if(!enabled()||clearing||!AdaptiveModel.eligible(accepted))return;
        worker.execute(()->{
            if(!enabled()||clearing)return;
            AdaptiveModel current=model;if(current==null)return;
            try{
                // Mutate a private copy; expose only successfully persisted learning.
                AdaptiveModel next=AdaptiveModel.decode(current.encode());
                if(next.observe(app,accepted,beforeEdit,edited)){save(next);model=next;state="";}
            }catch(Exception e){state="לא ניתן לשמור את הלמידה החדשה";}
        });
    }
    String correct(String app,String text){
        AdaptiveModel current=model;
        return enabled()&&!clearing&&current!=null?current.correct(app,text):text;
    }
    String choose(String app,List<String> candidates,float[] confidence){
        AdaptiveModel current=model;
        return enabled()&&!clearing&&current!=null?current.chooseAlternative(app,candidates,confidence):candidates.get(0);
    }
    String status(){
        if(clearing)return "מוחק את הזיכרון";
        AdaptiveModel current=model;
        String detail=current==null?"":current.acceptedCount()+" הכתבות מאושרות • "+current.gramCount()+" דפוסי שפה • "+current.editCount()+" תיקוני הקשר";
        return state.isEmpty()?detail:state+(detail.isEmpty()?"":"\n"+detail);
    }
    void clear(Runnable finished){
        clearing=true;
        worker.execute(()->{
            try{
                file.delete();
                if(file.getBaseFile().exists())throw new IOException("Delete failed");
                model=new AdaptiveModel();state="";
            }catch(Exception e){state="מחיקת הזיכרון נכשלה";}
            finally{clearing=false;if(finished!=null)finished.run();}
        });
    }
}
