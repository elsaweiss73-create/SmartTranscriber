/* SmartTranscriber - Hebrew-first contextual correction layer */
const $ = id => document.getElementById(id);
const STORAGE_KEY = 'st-dictionary-v2';
const defaults = {'תאורון':'תיאורון','פרומפט':'תיאורון','פרופמט':'תיאורון','פרומט':'תיאורון'};
const contextualRules = [
  {name:'מורין', test:t=>/(?<![\p{L}\p{N}_])מוריד(?![\p{L}\p{N}_])(?=\s*(?:למה|תני|תקראי|תראי|את|שלי|בואי))/u.test(t), replace:t=>t.replace(/(?<![\p{L}\p{N}_])מוריד(?![\p{L}\p{N}_])(?=\s*(?:למה|תני|תקראי|תראי|את|שלי|בואי))/gu,'מורין')},
  {name:'סבן', test:t=>/זבל(?=\s*(?:מתנשקת|מתנשקות|וסבן|סבל))/u.test(t), replace:t=>t.replace(/זבל(?=\s*(?:מתנשקת|מתנשקות|וסבן|סבל))/gu,'סבן')}
];
let dictionary = {...defaults};
try {
  const saved = localStorage.getItem(STORAGE_KEY) || localStorage.getItem('st-dictionary') || '{}';
  dictionary = {...defaults, ...(JSON.parse(saved) || {})};
  localStorage.setItem(STORAGE_KEY, JSON.stringify(dictionary));
} catch {}
let recognition = null;
function esc(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function save(){localStorage.setItem(STORAGE_KEY,JSON.stringify(dictionary));renderDictionary();}
function renderDictionary(){
  $('dictionary').innerHTML=Object.entries(dictionary).map(([a,b])=>'<li><b>'+esc(a)+'</b> ← '+esc(b)+' <button data-del="'+esc(a)+'" class="secondary">מחק</button></li>').join('');
  $('dictionary').querySelectorAll('[data-del]').forEach(x=>x.onclick=()=>{delete dictionary[x.dataset.del];save();preview();});
}
function escapeRegExp(s){return s.replace(/[.*+?^\${}()|[\]\\]/g,'\\$&');}
function replaceWholePhrase(text,from,to){
  const pattern=new RegExp('(^|[^\\p{L}\\p{N}_])('+escapeRegExp(from)+')(?=$|[^\\p{L}\\p{N}_])','gu');
  return text.replace(pattern,(_,prefix)=>prefix+to);
}
function fix(text){
  let out=text, changes=[];
  for(const rule of contextualRules){if(rule.test(out)){const before=out;out=rule.replace(out);if(out!==before)changes.push(rule.name+' (לפי הקשר)');}}
  for(const [from,to] of Object.entries(dictionary).sort((a,b)=>b[0].length-a[0].length)){
    const next=replaceWholePhrase(out,from,to);
    if(next!==out){out=next;changes.push(from+' ← '+to);}
  }
  return {out,changes:[...new Set(changes)]};
}
function preview(){const r=fix($('raw').value);$('smart').value=r.out;$('changes').textContent=r.changes.length?'תיקונים מוצעים לבדיקה: '+r.changes.join(' · '):'לא נמצאו תיקונים. אפשר להוסיף תיקון למילון האישי.';}
$('raw').addEventListener('input',preview);
$('apply').onclick=()=>{preview();$('status').textContent='התיקונים הוצעו — בדוק את התוצאה לפני שימוש.';};
$('undo').onclick=()=>{$('smart').value=$('raw').value;$('changes').textContent='התיקונים בוטלו.';};
$('add').onclick=()=>{const a=$('wrong').value.trim(),b=$('right').value.trim();if(!a||!b||a===b)return;dictionary[a]=b;save();$('wrong').value='';$('right').value='';preview();$('status').textContent='נשמר במילון האישי במכשיר הזה.';};
$('ai-correct').onclick=async()=>{
  const transcript=$('raw').value.trim();
  if(!transcript){$('status').textContent='אין טקסט לתיקון.';return;}
  const button=$('ai-correct');button.disabled=true;$('status').textContent='ה-AI בודק את התמלול…';
  try{
    const response=await fetch('/api/correct',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({transcript,dictionary})});
    const data=await response.json();
    if(!response.ok)throw new Error(data.error||'שגיאה בתיקון');
    $('smart').value=data.correctedText;
    const notes=(data.corrections||[]).map(x=>x.original+' ← '+x.corrected+(x.reason?' ('+x.reason+')':''));
    $('changes').textContent=notes.length?'תיקוני AI מוצעים: '+notes.join(' · '):'ה-AI לא מצא תיקונים ברורים.';
    $('status').textContent='בדיקת AI הסתיימה. המקור נשמר ללא שינוי.';
  }catch(error){$('status').textContent=error.message||'שגיאה בחיבור ל-AI.';}
  finally{button.disabled=false;}
};
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('smart').value);$('status').textContent='הטקסט המתוקן הועתק.';}catch(e){$('smart').select();$('status').textContent='סמן והעתק ידנית — ההעתקה האוטומטית אינה זמינה.';}};
$('clear').onclick=()=>{$('raw').value='';$('smart').value='';$('changes').textContent='עדיין אין תיקונים.';$('status').textContent='הטקסט נוקה.';};
const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
if(SR){
  recognition=new SR();recognition.continuous=true;recognition.interimResults=true;
  recognition.onresult=e=>{let finalText='',interim='';for(let i=e.resultIndex;i<e.results.length;i++){const phrase=e.results[i][0].transcript;if(e.results[i].isFinal)finalText+=phrase+' ';else interim+=phrase;}if(finalText)$('raw').value+=finalText;$('status').textContent=interim?'מקשיב: '+interim:'מקשיב…';preview();};
  recognition.onerror=e=>$('status').textContent='שגיאת זיהוי: '+e.error;
  recognition.onend=()=>{$('start').disabled=false;$('stop').disabled=true;if($('status').textContent.startsWith('מקשיב'))$('status').textContent='ההקלטה הסתיימה';};
  $('start').onclick=()=>{recognition.lang=$('language').value;try{recognition.start();$('start').disabled=true;$('stop').disabled=false;$('status').textContent='מקשיב…';}catch(e){$('status').textContent='המיקרופון כבר פעיל.';}};
  $('stop').onclick=()=>recognition.stop();
}else{$('start').disabled=true;$('status').textContent='זיהוי דיבור מובנה אינו נתמך בדפדפן הזה. אפשר להדביק טקסט ולתקן אותו כאן.';}
renderDictionary();preview();
