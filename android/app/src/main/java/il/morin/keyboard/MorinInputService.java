package il.morin.keyboard;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.*;
import android.speech.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

import java.util.*;

public final class MorinInputService extends InputMethodService {
    private static final int PAPER=0xffeef2f1, INK=0xff172d2b, ACCENT=0xff176b65, MUTED=0xff536967;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private PersonalStore store;
    private LinearLayout root, rows, previewActions;
    private TextView status, preview, mic;
    private boolean hebrew=true, symbols=false, niqqud=false, shift=false;
    private boolean active=false, awaiting=false, localEngine=false, rawMode=false, fallbackTried=false;
    private SpeechRecognizer speech;
    private EditorInfo editor;
    private long editorGeneration=0, recognitionGeneration=0;
    private long sessionStarted, silenceStart=0;
    private String lastPartial="", pausePrefix="", raw="", formatted="", context="", appScope="";
    private String lastInserted="", lastInsertedScope="", sharedContext="";
    private final List<Pause> pauses=new ArrayList<>();
    private static final class Pause {
        final String prefix;final boolean longPause;
        Pause(String p,boolean l){prefix=p;longPause=l;}
    }

    @Override public void onCreate(){super.onCreate();store=new PersonalStore(this);}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable background(int color,float radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private TextView label(String text,int size,int color){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5),dp(3),dp(5),dp(3));return t;
    }
    private TextView button(String text,int color,Runnable action){
        TextView b=label(text,16,color==ACCENT?Color.WHITE:INK);b.setBackground(background(color,8));
        b.setClickable(true);b.setFocusable(false);b.setOnClickListener(v->action.run());return b;
    }
    private LinearLayout row(LinearLayout parent,int height){
        LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        parent.addView(r,new LinearLayout.LayoutParams(-1,dp(height)));return r;
    }
    private void add(LinearLayout row,TextView view,float weight){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,weight);
        p.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(view,p);
    }

    @Override public View onCreateInputView(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(PAPER);
        root.setPadding(dp(3),dp(4),dp(3),dp(4));root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout toolbar=row(root,42);
        add(toolbar,button("⚙",Color.WHITE,this::openSettings),.7f);
        add(toolbar,button("🌐",Color.WHITE,this::switchLanguage),.7f);
        mic=button("🎙 הכתבה",ACCENT,this::toggleMic);add(toolbar,mic,2.4f);
        add(toolbar,button("למד",Color.WHITE,this::learnSelected),.95f);
        add(toolbar,button("הקשר",Color.WHITE,this::captureContext),1.1f);
        add(toolbar,button("↻",Color.WHITE,()->{cancelRecognition(true);clearPreview();setStatus("מוכן");}),.7f);
        status=label("Morin Keyboard",12,MUTED);status.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);root.addView(status);
        preview=label("",16,INK);preview.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);preview.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        preview.setBackground(background(Color.WHITE,8));preview.setMaxLines(3);preview.setVisibility(View.GONE);root.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        previewActions=row(root,37);
        add(previewActions,button("מקור / תיקון",Color.WHITE,()->{rawMode=!rawMode;refreshPreview("");}),1.25f);
        add(previewActions,button("הכנס טקסט",ACCENT,this::insertPreview),1.6f);
        add(previewActions,button("בטל",Color.WHITE,()->{cancelRecognition(true);clearPreview();setStatus("בוטל");}),.8f);
        previewActions.setVisibility(View.GONE);
        rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);root.addView(rows);
        buildKeys();updateControls();return root;
    }

    @Override public void onStartInput(EditorInfo info,boolean restarting){
        super.onStartInput(info,restarting);
        boolean same=restarting&&editor!=null&&info!=null&&Objects.equals(editor.packageName,info.packageName)&&editor.fieldId==info.fieldId;
        cancelRecognition(true);editor=info;editorGeneration++;
        clearPreview();if(!same){lastInserted="";lastInsertedScope="";sharedContext="";}setStatus(sensitive()?"מצב פרטי: הקלדה בלבד":"Morin Keyboard");
    }
    @Override public void onStartInputView(EditorInfo info,boolean restarting){
        super.onStartInputView(info,restarting);editor=info;
        if(info!=null && (info.inputType&InputType.TYPE_MASK_CLASS)==InputType.TYPE_CLASS_NUMBER){symbols=true;niqqud=false;}
        if(rows!=null){buildKeys();updateControls();}
    }
    @Override public void onFinishInputView(boolean finishingInput){
        cancelRecognition(true);clearPreview();lastInserted="";lastInsertedScope="";sharedContext="";super.onFinishInputView(finishingInput);
    }
    @Override public void onFinishInput(){
        cancelRecognition(true);clearPreview();editor=null;editorGeneration++;lastInserted="";lastInsertedScope="";sharedContext="";super.onFinishInput();
    }
    @Override public void onWindowHidden(){cancelRecognition(true);clearPreview();lastInserted="";lastInsertedScope="";sharedContext="";super.onWindowHidden();}
    @Override public void onDestroy(){cancelRecognition(true);super.onDestroy();}
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    @Override public void onCurrentInputMethodSubtypeChanged(InputMethodSubtype subtype){
        super.onCurrentInputMethodSubtypeChanged(subtype);
        if(subtype!=null){String locale=subtype.getLocale();hebrew=locale.startsWith("he")||locale.startsWith("iw");if(rows!=null)buildKeys();}
    }

    private boolean sensitive(){
        if(editor==null)return true;
        int type=editor.inputType, cls=type&InputType.TYPE_MASK_CLASS, variation=type&InputType.TYPE_MASK_VARIATION;
        if(cls==InputType.TYPE_NULL)return true;
        return (cls==InputType.TYPE_CLASS_TEXT &&
                (variation==InputType.TYPE_TEXT_VARIATION_PASSWORD||variation==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD||
                 variation==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))||
               (cls==InputType.TYPE_CLASS_NUMBER&&variation==InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    }
    private boolean personalAllowed(){return !sensitive()&&(editor.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0;}
    private String currentScope(){return editor==null||editor.packageName==null?"":editor.packageName;}
    private void setStatus(String s){if(status!=null)status.setText(s);}
    private void updateControls(){
        if(mic!=null){mic.setText(active||awaiting?"■ עצור":"🎙 הכתבה");mic.setAlpha(sensitive()?.45f:1f);}
        if(previewActions!=null)previewActions.setVisibility(!raw.isEmpty()&&!active&&!awaiting?View.VISIBLE:View.GONE);
    }
    private void switchLanguage(){hebrew=!hebrew;symbols=false;niqqud=false;shift=false;buildKeys();}
    private void openSettings(){
        cancelRecognition(true);clearPreview();sharedContext="";
        Intent i=new Intent(this,SetupActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
    }
    private void letterRow(String[] chars){
        LinearLayout r=row(rows,42);
        for(String key:chars)add(r,button(key,Color.WHITE,()->commitKey(key)),1);
    }
    private void buildKeys(){
        if(rows==null)return;rows.removeAllViews();
        if(niqqud){
            letterRow(new String[]{"ְ","ֱ","ֲ","ֳ","ִ","ֵ","ֶ","ַ"});
            letterRow(new String[]{"ָ","ֹ","ֻ","ּ","ׁ","ׂ","ֺ","ֿ"});
            letterRow(new String[]{"׳","״","־","(",")","!",":","?"});
        }else if(symbols){
            letterRow(new String[]{"1","2","3","4","5","6","7","8","9","0"});
            letterRow(new String[]{"@","#","₪","$","%","&","(",")","-","+"});
            letterRow(new String[]{"!","?","/","\\","'","\"",";",":","🙂","❤️"});
        }else if(hebrew){
            letterRow(new String[]{"ק","ר","א","ט","ו","ן","ם","פ"});
            letterRow(new String[]{"ש","ד","ג","כ","ע","י","ח","ל","ך","ף"});
            letterRow(new String[]{"ז","ס","ב","ה","נ","מ","צ","ת","ץ"});
        }else{
            letterRow(english("qwertyuiop"));letterRow(english("asdfghjkl"));letterRow(english("zxcvbnm"));
        }
        LinearLayout bottom=row(rows,45);
        add(bottom,button(symbols||niqqud?"ABC":"123",0xffd9e3e0,()->{symbols=!(symbols||niqqud);niqqud=false;buildKeys();}),1.1f);
        add(bottom,button(hebrew?"נִקּוּד":"⇧",0xffd9e3e0,()->{if(hebrew){niqqud=!niqqud;symbols=false;}else shift=!shift;buildKeys();}),1.1f);
        add(bottom,button(",",Color.WHITE,()->commitKey(",")),.65f);
        TextView space=button(hebrew?"עברית":"English",Color.WHITE,()->commitKey(" "));
        space.setOnLongClickListener(v->{((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();return true;});add(bottom,space,3.4f);
        add(bottom,button(".",Color.WHITE,()->commitKey(".")),.65f);
        add(bottom,button("⌫",0xffd9e3e0,this::backspace),1f);
        add(bottom,button("↵",ACCENT,this::enter),1f);
    }
    private String[] english(String s){if(shift)s=s.toUpperCase(Locale.US);return s.split("");}
    private void commitKey(String s){
        if(active||awaiting){cancelRecognition(true);clearPreview();}
        InputConnection ic=getCurrentInputConnection();if(ic!=null)ic.commitText(s,1);
        if(shift&&!hebrew&&!symbols){shift=false;buildKeys();}
    }
    private void backspace(){
        if(active||awaiting){cancelRecognition(true);clearPreview();}
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        // Only discard the selection on a direct user key press.
        CharSequence sel=ic.getSelectedText(0);
        if(sel!=null&&sel.length()>0)ic.commitText("",1);
        else if(Build.VERSION.SDK_INT>=24)ic.deleteSurroundingTextInCodePoints(1,0);
        else ic.deleteSurroundingText(1,0);
    }
    private void enter(){
        if(active||awaiting){cancelRecognition(true);clearPreview();}
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        int action=editor==null?EditorInfo.IME_ACTION_NONE:editor.imeOptions&EditorInfo.IME_MASK_ACTION;
        if(editor!=null&&(editor.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)==0&&
           action!=EditorInfo.IME_ACTION_NONE&&action!=EditorInfo.IME_ACTION_UNSPECIFIED)ic.performEditorAction(action);
        else ic.commitText("\n",1);
    }

    private void captureContext(){
        if(!personalAllowed()||active||awaiting){setStatus("הקשר אינו זמין בשדה זה או בזמן הקלטה");return;}
        android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if(clipboard==null||!clipboard.hasPrimaryClip()){setStatus("העתק קודם את הטקסט מהשיחה שתרצה להוסיף");return;}
        try{
            ClipData data=clipboard.getPrimaryClip();
            if(data==null||data.getItemCount()==0||data.getItemAt(0).getText()==null){setStatus("לא נמצא טקסט שהועתק");return;}
            String chosen=data.getItemAt(0).getText().toString();
            sharedContext=chosen.substring(Math.max(0,chosen.length()-3000));
            setStatus("הקשר הועתק לזיכרון זמני עבור ההכתבה הבאה בלבד ("+sharedContext.length()+" תווים)");
        }catch(RuntimeException e){setStatus("לא ניתן לקרוא את הטקסט שהועתק");}
    }

    private void toggleMic(){
        if(active||awaiting){stopAndFinalize();return;}
        if(sensitive()){setStatus("הכתבה אינה זמינה בשדות סיסמה או בשדות מוגנים");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){setStatus("יש לאשר מיקרופון בהגדרות Morin");openSettings();return;}
        clearPreview();appScope=currentScope();fallbackTried=false;
        if(personalAllowed()&&store.prefs.getBoolean("field_context",true)){
            InputConnection ic=getCurrentInputConnection();
            if(ic!=null)try{
                CharSequence before=ic.getTextBeforeCursor(600,0),after=ic.getTextAfterCursor(200,0);
                context=(before==null?"":before.toString())+" "+(after==null?"":after.toString());
            }catch(RuntimeException ignored){}
        }
        if(personalAllowed()&&!sharedContext.isEmpty())context+=" "+sharedContext;
        sharedContext="";active=true;sessionStarted=SystemClock.elapsedRealtime();
        startRecognizer(false);updateControls();
    }
    private void startRecognizer(boolean forceSystem){
        if(!active||sensitive()||!currentScope().equals(appScope)){cancelRecognition(true);return;}
        boolean allowSystem=store.prefs.getBoolean("system_speech",false);
        try {
            destroyRecognizer();
            localEngine=!forceSystem&&Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
            if(localEngine)speech=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            else if(allowSystem&&SpeechRecognizer.isRecognitionAvailable(this))speech=SpeechRecognizer.createSpeechRecognizer(this);
            else{
                active=false;awaiting=false;setStatus("אין מנוע מקומי זמין. אפשר מנוע מערכת בהגדרות.");updateControls();return;
            }
            fallbackTried|=forceSystem;
            long token=++recognitionGeneration, field=editorGeneration;
            lastPartial="";pausePrefix="";silenceStart=0;pauses.clear();
            speech.setRecognitionListener(new RecognitionListener(){
                boolean valid(){return token==recognitionGeneration&&field==editorGeneration&&!sensitive()&&currentScope().equals(appScope);}
                @Override public void onReadyForSpeech(Bundle p){if(valid())setStatus(localEngine?"מקשיבה במכשיר…":"מקשיבה באמצעות מנוע המערכת…");}
                @Override public void onBeginningOfSpeech(){if(valid())setStatus("מקשיבה…");}
                @Override public void onRmsChanged(float rms){
                    if(!valid()||!store.prefs.getBoolean("punctuation",true))return;
                    long now=SystemClock.elapsedRealtime();
                    if(rms<1.5f){if(silenceStart==0){silenceStart=now;pausePrefix=lastPartial;}}
                    else if(rms>=2.5f&&silenceStart!=0){
                        long gap=now-silenceStart;
                        if(gap>=480&&gap<=3500&&!pausePrefix.isEmpty()&&pauses.size()<20)pauses.add(new Pause(pausePrefix,gap>=1050));
                        silenceStart=0;pausePrefix="";
                    }
                }
                @Override public void onBufferReceived(byte[] buffer){}
                @Override public void onEndOfSpeech(){if(valid())setStatus("מעבדת את ההכתבה…");}
                @Override public void onError(int error){
                    if(!valid())return;
                    boolean languageError=error==12||error==13;
                    if(active&&localEngine&&languageError&&allowSystem&&!fallbackTried){
                        handler.post(()->{if(valid()&&active)startRecognizer(true);});return;
                    }
                    active=false;awaiting=false;fallbackTried=false;
                    destroyRecognizer();recognitionGeneration++;
                    setStatus(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT?"לא זוהה דיבור; אפשר לנסות שוב":languageError?"השפה לא זמינה במנוע המקומי":"זיהוי הדיבור נכשל ("+error+")");
                    refreshPreview("");updateControls();
                }
                @Override public void onResults(Bundle data){
                    if(!valid())return;
                    String text=best(data);
                    if(!text.isEmpty())appendFinal(original(data,text),text);
                    awaiting=false;destroyRecognizer();recognitionGeneration++;
                    refreshPreview("");
                    if(active&&!text.isEmpty()&&SystemClock.elapsedRealtime()-sessionStarted<90000&&raw.length()<3600){
                        long expected=editorGeneration;
                        setStatus("אפשר להמשיך לדבר…");
                        handler.postDelayed(()->{if(active&&expected==editorGeneration)startRecognizer(fallbackTried);},220);
                    }else{active=false;setStatus(raw.isEmpty()?"לא זוהה טקסט":"בדוק את התמלול והכנס אותו");}
                    updateControls();
                }
                @Override public void onPartialResults(Bundle data){
                    if(!valid())return;lastPartial=best(data);refreshPreview(lastPartial);
                }
                @Override public void onEvent(int eventType,Bundle params){}
            });
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,hebrew?"he-IL":"en-US");
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,localEngine);
            if(Build.VERSION.SDK_INT>=33&&store.prefs.getBoolean("punctuation",true))
                i.putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING,RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY);
            speech.startListening(i);awaiting=false;setStatus("מתחילה להקשיב…");
            long tokenForTimeout=recognitionGeneration;
            handler.postDelayed(()->{if(active&&recognitionGeneration==tokenForTimeout)stopAndFinalize();},Math.max(1000,90000-(SystemClock.elapsedRealtime()-sessionStarted)));
        }catch(RuntimeException e){active=false;awaiting=false;destroyRecognizer();setStatus("לא ניתן להפעיל את מנוע הדיבור");updateControls();}
    }
    private String best(Bundle data){
        ArrayList<String> results=data==null?null:data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return results==null||results.isEmpty()||results.get(0)==null?"":results.get(0).trim();
    }
    private String original(Bundle data,String formattedText){
        ArrayList<String> results=data==null?null:data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if(Build.VERSION.SDK_INT>=33&&store.prefs.getBoolean("punctuation",true)&&results!=null&&results.size()==2&&results.get(1)!=null){
            String candidate=results.get(1).trim();
            // Android's formatting mode returns formatted then raw; an engine that ignores
            // formatting may instead return N-best guesses, so accept only the same words.
            if(CorrectionEngine.wordsOnly(candidate).equalsIgnoreCase(CorrectionEngine.wordsOnly(formattedText)))return candidate;
        }
        return formattedText;
    }
    private void appendFinal(String text,String preferredFormatting){
        String candidate=preferredFormatting;
        if(store.prefs.getBoolean("punctuation",true)){
            for(Pause p:pauses)candidate=CorrectionEngine.applyPause(candidate,p.prefix,p.longPause);
        }
        raw=join(raw,text,false);formatted=join(formatted,candidate,store.prefs.getBoolean("punctuation",true));
        if(raw.length()>4000){raw=raw.substring(0,4000);formatted=formatted.substring(0,Math.min(4000,formatted.length()));active=false;}
    }
    private String join(String a,String b,boolean sentenceBreak){
        if(a.isEmpty())return b;if(b.isEmpty())return a;
        String separator=" ";
        if(sentenceBreak&&!a.matches("(?s).*[.!?,;:…]$")&&!a.matches("(?s).*\\s(?:ו|אבל|כי|או|של|and|or)$")&&a.split("\\s+").length>=3)separator=". ";
        return a+separator+b;
    }
    private String corrected(String partial){
        String source=join(formatted,partial,false);
        List<CorrectionEngine.Rule> rules=personalAllowed()?store.rules(appScope):Collections.emptyList();
        return CorrectionEngine.correct(source,appScope,context,rules,store.prefs.getBoolean("punctuation",true),store.prefs.getBoolean("name_niqqud",false)).text;
    }
    private void refreshPreview(String partial){
        if(preview==null)return;String text=rawMode?join(raw,partial,false):corrected(partial);
        preview.setText(text);preview.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);updateControls();
    }
    private void stopAndFinalize(){
        if(awaiting){cancelRecognition(false);setStatus("בדוק את התמלול והכנס אותו");refreshPreview("");return;}
        active=false;
        if(speech!=null){
            awaiting=true;setStatus("מסיימת את ההכתבה…");updateControls();
            try{speech.stopListening();}catch(RuntimeException e){awaiting=false;destroyRecognizer();refreshPreview("");}
            long token=recognitionGeneration;
            handler.postDelayed(()->{if(awaiting&&token==recognitionGeneration){
                if(!lastPartial.isEmpty())appendFinal(lastPartial,lastPartial);
                awaiting=false;destroyRecognizer();recognitionGeneration++;setStatus("תוצאה חלקית — מומלץ לבדוק");refreshPreview("");
            }},3500);
        }else{awaiting=false;setStatus("בדוק את התמלול והכנס אותו");refreshPreview("");}
    }
    private void destroyRecognizer(){if(speech!=null){try{speech.destroy();}catch(RuntimeException ignored){}speech=null;}}
    private void cancelRecognition(boolean discard){
        active=false;awaiting=false;recognitionGeneration++;handler.removeCallbacksAndMessages(null);
        if(speech!=null){try{speech.cancel();}catch(RuntimeException ignored){}destroyRecognizer();}
        if(discard){raw="";formatted="";lastPartial="";context="";appScope="";pauses.clear();}
        updateControls();
    }
    private void clearPreview(){raw="";formatted="";lastPartial="";context="";appScope="";rawMode=false;pauses.clear();
        if(preview!=null){preview.setText("");preview.setVisibility(View.GONE);}updateControls();}
    private void insertPreview(){
        if(sensitive()||active||awaiting||raw.isEmpty()||!currentScope().equals(appScope))return;
        String t=rawMode?raw:corrected("");
        InputConnection ic=getCurrentInputConnection();if(ic==null||t.isEmpty())return;
        String prefix="";
        // Avoid reading the field if local contextual access is disabled.
        if(personalAllowed()&&store.prefs.getBoolean("field_context",true)){
            CharSequence prev=ic.getTextBeforeCursor(1,0);
            if(prev!=null&&prev.length()>0&&!Character.isWhitespace(prev.charAt(0))&&!t.matches("^[,.;:!?].*"))prefix=" ";
        }
        if(ic.commitText(prefix+t,1)){
            lastInserted=personalAllowed()?t:"";lastInsertedScope=currentScope();clearPreview();setStatus("הוכנס. לתיקון נלמד: ערוך, סמן את המשפט ולחץ למד.");
        }else setStatus("לא ניתן להכניס לשדה");
    }
    private void learnSelected(){
        if(!personalAllowed()||lastInserted.isEmpty()||!currentScope().equals(lastInsertedScope)){
            setStatus("הכתֵב תחילה והכנס את התוצאה. אפשר להוסיף תיקון ידני בהגדרות.");return;
        }
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        CharSequence sel=ic.getSelectedText(0);
        if(sel==null||sel.length()==0){setStatus("סמן את המשפט המתוקן בשדה העריכה ולחץ למד.");return;}
        CorrectionEngine.Rule r=CorrectionEngine.inferSingleEdit(lastInserted,sel.toString());
        if(r==null){setStatus("לא זוהה תיקון בודד וקצר. אפשר ללמד ידנית בהגדרות.");return;}
        if(store.learn(currentScope(),r.from,r.to)){
            setStatus("נלמד באפליקציה הזאת: "+r.from+" ← "+r.to);lastInserted=sel.toString();
        }else setStatus("התיקון לא נשמר");
    }
}
