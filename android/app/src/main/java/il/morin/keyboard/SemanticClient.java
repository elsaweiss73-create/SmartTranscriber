package il.morin.keyboard;

import android.content.*;
import android.os.*;

/** Foreground-only, cancellable request scoped to the current preview. */
final class SemanticClient {
    interface Callback{void done(String value,String status);}
    private final Context context;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Messenger service;
    private ServiceConnection connection;
    private long request=0;
    SemanticClient(Context c){context=c;}
    void correct(String text,String contextHint,Callback callback){
        cancel();
        long id=SystemClock.elapsedRealtimeNanos();request=id;
        Messenger receiver=new Messenger(new Handler(Looper.getMainLooper(),m->{
            if(m.what!=LocalSemanticService.RESULT||m.getData().getLong("id")!=request)return true;
            String value=m.getData().getString("value"),status=m.getData().getString("status");
            finish();callback.done(value,status);return true;
        }));
        connection=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName name,IBinder binder){
                if(request!=id)return;service=new Messenger(binder);
                Message m=Message.obtain(null,LocalSemanticService.START);Bundle b=new Bundle();
                b.putLong("id",id);b.putString("text",text);b.putString("context",contextHint);m.setData(b);m.replyTo=receiver;
                try{service.send(m);}catch(RemoteException e){finish();callback.done(null,"המנוע המקומי לא זמין");}
            }
            @Override public void onServiceDisconnected(ComponentName name){if(request==id){finish();callback.done(null,"תהליך המודל המקומי נסגר");}}
            @Override public void onBindingDied(ComponentName name){onServiceDisconnected(name);}
        };
        if(!context.bindService(new Intent(context,LocalSemanticService.class),connection,Context.BIND_AUTO_CREATE)){
            connection=null;request=0;callback.done(null,"לא ניתן להפעיל את המודל המקומי");return;
        }
        handler.postDelayed(()->{if(request==id){cancel();callback.done(null,"תם זמן ההמתנה; נשמר התיקון הרגיל");}},50000);
    }
    private void finish(){
        request=0;handler.removeCallbacksAndMessages(null);service=null;
        if(connection!=null){try{context.unbindService(connection);}catch(IllegalArgumentException ignored){}connection=null;}
    }
    void cancel(){
        if(service!=null&&request!=0){
            Message m=Message.obtain(null,LocalSemanticService.CANCEL);Bundle b=new Bundle();b.putLong("id",request);m.setData(b);
            try{service.send(m);}catch(RemoteException ignored){}
        }
        finish();
    }
}
