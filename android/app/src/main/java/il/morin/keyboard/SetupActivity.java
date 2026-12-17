package il.morin.keyboard;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class SetupActivity extends Activity {
    private PersonalStore store;
    private AdaptiveMemory memory;
    private TextView count, memoryCount, semanticStatus;
    private ModelInstaller installer;
    private Button installButton,cancelButton;
    private final Handler modelHandler=new Handler(Looper.getMainLooper());
    private final Runnable refreshTask=new Runnable(){public void run(){refreshSemantic();modelHandler.postDelayed(this,1000);}};
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setPadding(0,dp(6),0,dp(6));return v;}
    private Button button(String t,Runnable run){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->run.run());return b;}
    private void toggle(LinearLayout root,String label,String key,boolean def){
        Switch s=new Switch(this);s.setText(label);s.setChecked(store.prefs.getBoolean(key,def));
        s.setOnCheckedChangeListener((v,b)->store.prefs.edit().putBoolean(key,b).apply());root.addView(s);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);store=PersonalStore.get(this);memory=AdaptiveMemory.get(this);installer=new ModelInstaller(this);
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(22),dp(22),dp(22),dp(22));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);scroll.addView(root);setContentView(scroll);
        TextView title=text("Morin Keyboard AI — התקנת מודל אוטומטית",28);title.setTextColor(0xff176b65);root.addView(title);
        root.addView(text("הפעל את המקלדת והתחל להכתיב בכל אפליקציה.",17));
        root.addView(button("1. הפעלת המקלדת",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        root.addView(button("2. בחירת Morin Keyboard",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker()));
        root.addView(button("3. אישור מיקרופון",()->{
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},5);
            else Toast.makeText(this,"המיקרופון כבר מאושר",Toast.LENGTH_SHORT).show();
        }));
        root.addView(text("הכתבה ופרטיות",21));
        root.addView(text("ההכתבה מופעלת רק בלחיצה על המיקרופון ונעצרת במעבר אפליקציה או שדה. אין שרת של Morin ואין API בתשלום. הרשאת האינטרנט משמשת רק להורדה חד־פעמית של קובץ מודל פומבי דרך מנהל ההורדות של Android; טקסט, הכתבות והקשר אינם נשלחים. זיהוי הקול המקומי תלוי במנוע ובשפות המותקנות במכשיר. אם תאפשר את מנוע המערכת, הוא עשוי לעבד קול בענן לפי הגדרותיו.",14));
        toggle(root,"אפשר מנוע דיבור של המערכת כשאין זיהוי מקומי","system_speech",false);
        toggle(root,"השתמש בטקסט של שדה העריכה הנוכחי לתיקון מקומי","field_context",true);
        toggle(root,"פיסוק חכם והפסקות","punctuation",true);
        toggle(root,"ניקוד השם מורין","name_niqqud",false);
        root.addView(text("למידה אוטומטית וזיכרון מקומי",21));
        root.addView(text("בהפעלת הלמידה, רק הכתבות שאישרת והכנסת לשדה משמשות ללימוד זוגות ושלשות מילים ותיקונים בהקשר. אין שמירת שיחות שלמות, הקשות ברקע או אודיו. הנתונים מוצפנים במכשיר, נפרדים בין אפליקציות, ואינם מועברים לשרת. אפשר להשבית ולמחוק בכל עת.",14));
        toggle(root,"אפשר למידה אוטומטית מהכתבות מאושרות","adaptive_learning",false);
        memoryCount=text("",14);root.addView(memoryCount);refreshMemory();
        root.addView(button("רענן מצב זיכרון",this::refreshMemory));
        root.addView(button("מחק זיכרון למידה אוטומטית",()->new AlertDialog.Builder(this)
            .setMessage("למחוק את דפוסי השפה והתיקונים האוטומטיים? המילון הידני לא יימחק.")
            .setNegativeButton("ביטול",null).setPositiveButton("מחק",(d,w)->{
                memory.clear(()->runOnUiThread(this::refreshMemory));refreshMemory();
            }).show()));
        root.addView(text("מודל שפה מקומי",21));
        root.addView(text("Morin בחרה את Qwen3 1.7B, שהוביל בבדיקה המשולבת; DictaLM 3.0 1.7B הוא החלופה האוטומטית למכשיר עם פחות זיכרון או מקום פנוי. ההתקנה מוצעת רק אם המכשיר מתאים לפי בדיקות האחסון והזיכרון. הקובץ מזוהה מראש ומאומת עם SHA‑256 לפני התקנה. לאחר מכן התיקון מתבצע מקומית, ללא חיבור וללא דמי שימוש.",14));
        semanticStatus=text("",14);root.addView(semanticStatus);
        installButton=button("התקן מודל מומלץ",this::confirmInstall);root.addView(installButton);
        cancelButton=button("בטל הורדה",()->{installer.cancel();refreshSemantic();});root.addView(cancelButton);
        toggle(root,"הפעל תיקון AI אוטומטי לאחר הכתבה","semantic_auto",true);
        root.addView(button("הסר מודל מקומי",()->new AlertDialog.Builder(this).setMessage("להסיר את המודל שהותקן במכשיר? זיכרון הלמידה לא יימחק.")
            .setNegativeButton("ביטול",null).setPositiveButton("הסר",(d,w)->{installer.removeInstalled();refreshSemantic();}).show()));
        refreshSemantic();
        root.addView(text("מילון אישי",21));
        count=text("",14);root.addView(count);refreshCount();
        EditText wrong=new EditText(this);wrong.setHint("כפי שתומלל");root.addView(wrong);
        EditText right=new EditText(this);right.setHint("כפי שהתכוונת (אפשר גם ניקוד)");root.addView(right);
        root.addView(button("למד תיקון בכל האפליקציות",()->{
            if(store.learn("*",wrong.getText().toString(),right.getText().toString())){
                wrong.setText("");right.setText("");refreshCount();
                Toast.makeText(this,"התיקון נשמר במכשיר",Toast.LENGTH_SHORT).show();
            }else Toast.makeText(this,"לא נשמר: בדוק את שתי המילים או הביטויים",Toast.LENGTH_LONG).show();
        }));
        root.addView(button("מחק את כל התיקונים האישיים",()->new AlertDialog.Builder(this)
                .setMessage("למחוק את כל התיקונים שנלמדו?").setNegativeButton("ביטול",null)
                .setPositiveButton("מחק",(d,w)->{store.clear();refreshCount();}).show()));
        root.addView(text("במקלדת: הכתבה → בדוק מקור או תיקון → ערוך לפי הצורך באמצעות מקשי המקלדת → הכנס. כשהלמידה פעילה, תיקונים בעריכה לפני ההכנסה נלמדים אוטומטית. לתיקון לאחר הכנסה, סמן את המשפט המתוקן ולחץ למד. כפתור פרטי משבית למידה, הקשר ומנוע דיבור בענן.",14));
        root.addView(text("גרסת 0.4.0 — התקנת מודל אוטומטית • עברית ואנגלית",13));
    }
    @Override protected void onResume(){
        super.onResume();if(count!=null)refreshCount();refreshMemory();
        modelHandler.removeCallbacks(refreshTask);modelHandler.post(refreshTask);
    }
    @Override protected void onPause(){modelHandler.removeCallbacks(refreshTask);super.onPause();}
    private void refreshSemantic(){
        if(semanticStatus==null||installer==null)return;
        boolean busy=installer.busy();
        String status=installer.status();
        ModelCatalog.Candidate recommended=installer.recommended(),installed=SemanticModelFile.installed(this);
        if(!busy&&installed==null&&recommended!=null)status+="\nהמודל שנבחר: "+recommended.name+" • "+ModelInstaller.human(recommended.bytes);
        if(!busy&&installed==null&&recommended==null)status+="\nהמודל החלופי דורש לפחות כ־3.32 GiB זיכרון RAM כולל וכ־2.35 GB שטח פנוי זמני. התיקון הרגיל עדיין זמין.";
        semanticStatus.setText(status);
        installButton.setEnabled(!busy&&recommended!=null&&installed!=recommended);
        cancelButton.setVisibility(busy?View.VISIBLE:View.GONE);
    }
    private void confirmInstall(){
        ModelCatalog.Candidate c=installer.recommended();
        if(c==null){Toast.makeText(this,"אין די זיכרון או שטח אחסון פנוי",Toast.LENGTH_LONG).show();return;}
        new AlertDialog.Builder(this).setTitle("התקנת המודל שבחרה Morin")
            .setMessage(c.name+"\nהורדה חד־פעמית של "+ModelInstaller.human(c.bytes)+". מומלץ Wi‑Fi כדי לא לצרוך חבילת גלישה. אין תשלום על השירות.")
            .setPositiveButton("Wi‑Fi בלבד",(d,w)->startInstall(false))
            .setNeutralButton("גם נתונים סלולריים",(d,w)->new AlertDialog.Builder(this)
                .setMessage("הורדה של "+ModelInstaller.human(c.bytes)+" עשויה לצרוך חבילת גלישה. לאשר?")
                .setNegativeButton("ביטול",null).setPositiveButton("אשר",(dialog,which)->startInstall(true)).show())
            .setNegativeButton("ביטול",null).show();
    }
    private void startInstall(boolean mobile){
        Toast.makeText(this,installer.start(mobile),Toast.LENGTH_LONG).show();refreshSemantic();
    }
    private void refreshMemory(){if(memoryCount!=null)memoryCount.setText(memory.status());}
    private void refreshCount(){int n=store.count();count.setText(n<0?"המילון המוצפן אינו זמין":n+" תיקונים אישיים נשמרו");}
}
