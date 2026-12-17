package il.morin.keyboard;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** One explicit, system-managed model download. No draft text or user data is sent. */
final class ModelInstaller {
    private static final String ID="download_id",CANDIDATE="candidate",STATUS="status";
    private static final Object LOCK=new Object();
    private static final AtomicBoolean VERIFYING=new AtomicBoolean();
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Context context;
    private final DownloadManager manager;
    private final SharedPreferences prefs;
    ModelInstaller(Context c){
        context=c.getApplicationContext();manager=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
        prefs=context.getSharedPreferences("morin_model_install",Context.MODE_PRIVATE);
    }
    ModelCatalog.Candidate recommended(){
        ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();am.getMemoryInfo(mem);
        File external=context.getExternalFilesDir(null);
        if(external==null)return null;
        return ModelCatalog.select(mem.totalMem,Math.min(context.getNoBackupFilesDir().getUsableSpace(),external.getUsableSpace()));
    }
    boolean busy(){return prefs.getLong(ID,-1)>=0||VERIFYING.get();}
    String start(boolean mobileData){
        synchronized(LOCK){
            if(busy())return "התקנה כבר מתבצעת.";
            if(manager==null)return "שירות ההורדות של Android אינו זמין.";
            ModelCatalog.Candidate c=recommended();
            if(c==null)return "אין מספיק זיכרון RAM או מקום פנוי להורדת המודל.";
            if(SemanticModelFile.installed(context)==c)return "המודל המתאים כבר מותקן.";
            File ext=context.getExternalFilesDir(null);
            if(ext==null)return "אחסון ההורדה לא זמין.";
            String filename="morin-model-"+c.id+".download";
            File destination=new File(ext,filename);
            if(destination.exists()&&!destination.delete())return "לא ניתן לנקות הורדה זמנית.";
            try{
                DownloadManager.Request request=new DownloadManager.Request(Uri.parse(c.url));
                request.setTitle("Morin Keyboard — מודל שפה").setDescription(c.name);
                request.setMimeType("application/octet-stream");
                request.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI|(mobileData?DownloadManager.Request.NETWORK_MOBILE:0));
                request.setAllowedOverRoaming(false);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalFilesDir(context,null,filename);
                long id=manager.enqueue(request);
                if(!prefs.edit().putLong(ID,id).putString(CANDIDATE,c.id).putString(STATUS,"ההורדה החלה").commit()){
                    manager.remove(id);return "לא ניתן לשמור את מצב ההורדה";
                }
                return "ההורדה החלה; אפשר לחזור למסך זה גם אחרי סגירת האפליקציה.";
            }catch(RuntimeException e){return "לא ניתן להתחיל הורדה במכשיר זה.";}
        }
    }
    /** Resume a completed pending download whenever the keyboard is opened, without
     * requiring the user to return to setup. Query and verification stay off the IME thread. */
    void resumePending(){
        if(prefs.getLong(ID,-1)>=0&&!VERIFYING.get())worker.execute(this::status);
    }
    String status(){
        long id=prefs.getLong(ID,-1);
        if(id<0){
            ModelCatalog.Candidate installed=SemanticModelFile.installed(context);
            if(installed!=null)return "מותקן ומאומת: "+installed.name+". התיקון מתבצע במכשיר.";
            String last=prefs.getString(STATUS,"");return last.isEmpty()?"המודל טרם הותקן.":last;
        }
        if(manager==null)return "שירות ההורדות של Android אינו זמין.";
        if(VERIFYING.get())return "מאמת ומתקין את המודל באחסון הפרטי…";
        ModelCatalog.Candidate candidate=ModelCatalog.byId(prefs.getString(CANDIDATE,""));
        if(candidate==null){fail(id,"מזהה מודל לא תקין");return "מזהה מודל לא תקין";}
        try(Cursor cursor=manager.query(new DownloadManager.Query().setFilterById(id))){
            if(cursor==null||!cursor.moveToFirst()){fail(id,"ההורדה לא נמצאה");return "ההורדה לא נמצאה";}
            int state=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            long done=cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            if(state==DownloadManager.STATUS_SUCCESSFUL){verify(id,candidate);return "מאמת ומתקין את המודל באחסון הפרטי…";}
            if(state==DownloadManager.STATUS_FAILED){fail(id,"ההורדה נכשלה; ניתן לנסות שוב.");return "ההורדה נכשלה; ניתן לנסות שוב.";}
            if(state==DownloadManager.STATUS_PAUSED||state==DownloadManager.STATUS_PENDING)
                return "ממתין לחיבור מתאים • "+human(done)+" / "+human(candidate.bytes);
            return "מוריד "+human(done)+" / "+human(candidate.bytes)+" ("+Math.max(0,Math.min(100,done*100/candidate.bytes))+"%)";
        }catch(RuntimeException e){return "לא ניתן לקרוא את מצב ההורדה כרגע.";}
    }
    static String human(long bytes){return String.format(java.util.Locale.ROOT,"%.0f MB",bytes/1_000_000.0);}
    private void verify(long id,ModelCatalog.Candidate c){
        if(!VERIFYING.compareAndSet(false,true))return;
        worker.execute(()->{
            File tmp=new File(context.getNoBackupFilesDir(),"semantic-install-"+id+".part");
            try{
                // A previous interrupted copy is overwritten; preserve any installed model.
                if(tmp.exists()&&!tmp.delete())throw new IOException("Temporary file unavailable");
                if(context.getNoBackupFilesDir().getUsableSpace()<c.bytes+64L*1024*1024)throw new IOException("Insufficient storage");
                try(FileInputStream in=new ParcelFileDescriptor.AutoCloseInputStream(manager.openDownloadedFile(id));
                    FileOutputStream out=new FileOutputStream(tmp)){
                    ModelVerifier.copy(in,out,c.bytes,c.sha256,()->prefs.getLong(ID,-1)!=id);
                    out.getFD().sync();
                }
                synchronized(LOCK){
                    if(prefs.getLong(ID,-1)!=id)return;
                    File target=SemanticModelFile.installedPath(context,c);
                    if(!tmp.renameTo(target))throw new IOException("Atomic rename failed");
                    prefs.edit().remove(ID).remove(CANDIDATE).putString(STATUS,"המודל הותקן ואומת").commit();
                    manager.remove(id);
                }
            }catch(Exception e){fail(id,"אימות או התקנה נכשלו; ניתן לנסות שוב.");}
            finally{if(tmp.exists())tmp.delete();VERIFYING.set(false);}
        });
    }
    private void fail(long id,String message){
        synchronized(LOCK){
            if(prefs.getLong(ID,-1)!=id)return;
            prefs.edit().remove(ID).remove(CANDIDATE).putString(STATUS,message).commit();
            try{manager.remove(id);}catch(RuntimeException ignored){}
        }
    }
    void cancel(){
        synchronized(LOCK){long id=prefs.getLong(ID,-1);if(id>=0)fail(id,"ההורדה בוטלה.");}
    }
    void removeInstalled(){
        synchronized(LOCK){
            cancel();
            for(ModelCatalog.Candidate c:ModelCatalog.all())SemanticModelFile.installedPath(context,c).delete();
            prefs.edit().putString(STATUS,"המודל הוסר.").apply();
        }
    }
}
