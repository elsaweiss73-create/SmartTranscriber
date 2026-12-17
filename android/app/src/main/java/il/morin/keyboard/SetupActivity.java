package il.morin.keyboard;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class SetupActivity extends Activity {
    private PersonalStore store;
    private AdaptiveMemory memory;
    private TextView count, memoryCount, semanticStatus;
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setPadding(0,dp(6),0,dp(6));return v;}
    private Button button(String t,Runnable run){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->run.run());return b;}
    private void toggle(LinearLayout root,String label,String key,boolean def){
        Switch s=new Switch(this);s.setText(label);s.setChecked(store.prefs.getBoolean(key,def));
        s.setOnCheckedChangeListener((v,b)->store.prefs.edit().putBoolean(key,b).apply());root.addView(s);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);store=PersonalStore.get(this);memory=AdaptiveMemory.get(this);
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(22),dp(22),dp(22),dp(22));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);scroll.addView(root);setContentView(scroll);
        TextView title=text("Morin Keyboard AI — ניסוי נפרד",28);title.setTextColor(0xff176b65);root.addView(title);
        root.addView(text("הפעל את המקלדת והתחל להכתיב בכל אפליקציה.",17));
        root.addView(button("1. הפעלת המקלדת",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        root.addView(button("2. בחירת Morin Keyboard",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker()));
        root.addView(button("3. אישור מיקרופון",()->{
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},5);
            else Toast.makeText(this,"המיקרופון כבר מאושר",Toast.LENGTH_SHORT).show();
        }));
        root.addView(text("הכתבה ופרטיות",21));
        root.addView(text("ההכתבה מופעלת רק בלחיצה על המיקרופון ונעצרת במעבר אפליקציה או שדה. אין שרת של Morin, אין API בתשלום ואין הרשאת אינטרנט במקלדת. זיהוי הקול המקומי תלוי במנוע ובשפות המותקנות במכשיר. אם תאפשר את מנוע המערכת, הוא עשוי לעבד קול בענן לפי הגדרותיו.",14));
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
        root.addView(text("מודל שפה מקומי — ניסוי",21));
        root.addView(text("אפשר לייבא קובץ GGUF תואם (ARM64, עד כ-1.8GB). המודל לא נכלל ב-APK, לא נשלח לשרת ולא נבחר אוטומטית. מומלץ לבדוק תאימות ורישיון לפני ייבוא. תיקון AI בשדה רגיל מופעל רק בלחיצה ונשאר בטיוטה לבדיקה; אם הזיכרון או המודל לא מתאימים, נשאר התיקון הרגיל.",14));
        semanticStatus=text("",14);root.addView(semanticStatus);refreshSemantic();
        root.addView(button("בחר קובץ GGUF",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i,51);
        }));
        root.addView(button("הסר מודל GGUF",()->new AlertDialog.Builder(this).setMessage("להסיר את עותק המודל המקומי?")
            .setNegativeButton("ביטול",null).setPositiveButton("הסר",(d,w)->SemanticModelFile.delete(this,message->runOnUiThread(()->{
                refreshSemantic();Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
            }))).show()));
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
        root.addView(text("גרסת ניסוי 0.3.0 — מנוע GGUF ניסיוני • עברית ואנגלית",13));
    }
    @Override protected void onResume(){super.onResume();if(count!=null)refreshCount();refreshMemory();refreshSemantic();}
    private void refreshSemantic(){
        if(semanticStatus!=null)semanticStatus.setText(SemanticModelFile.available(this)?
            "קובץ GGUF קיים במכשיר — טרם נבדקה תאימות":"לא יובא מודל GGUF");
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=51||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        semanticStatus.setText("מייבא קובץ למכשיר…");
        SemanticModelFile.importFile(this,data.getData(),message->runOnUiThread(()->{
            refreshSemantic();Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        }));
    }
    private void refreshMemory(){if(memoryCount!=null)memoryCount.setText(memory.status());}
    private void refreshCount(){int n=store.count();count.setText(n<0?"המילון המוצפן אינו זמין":n+" תיקונים אישיים נשמרו");}
}
