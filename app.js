const $ = id => document.getElementById(id);
const defaults = {'מוריד':'מורין','זבל':'סבן','פרומפט':'תיאורון','תאורון':'תיאורון'};
let dictionary = Object.assign({}, defaults, JSON.parse(localStorage.getItem('st-dictionary') || '{}'));
let recognition = null;
function esc(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function render(){ $('dictionary').innerHTML=Object.entries(dictionary).map(([a,b])=>'<li><b>'+esc(a)+'</b> ← '+esc(b)+' <button data-del="'+esc(a)+'" class="secondary">מחק</button></li>').join(''); $('dictionary').querySelectorAll('[data-del]').forEach(x=>x.onclick=()=>{delete dictionary[x.dataset.del];save();}); }
function save(){localStorage.setItem('st-dictionary',JSON.stringify(dictionary));render();}
function fix(text){let out=text, changes=[];for(const [a,b] of Object.entries(dictionary)){if(out.includes(a)){out=out.split(a).join(b);changes.push(a+' ← '+b);}}return {out,changes};}
function preview(){const r=fix($('raw').value);$('smart').value=r.out;$('changes').textContent=r.changes.length?'תיקונים מוצעים: '+r.changes.join(' · '):'לא נמצאו תיקונים מהמילון.';}
$('raw').addEventListener('input',preview);$('apply').onclick=preview;$('undo').onclick=()=>{$('smart').value=$('raw').value;$('changes').textContent='התיקונים בוטלו.';};
$('add').onclick=()=>{const a=$('wrong').value.trim(),b=$('right').value.trim();if(!a||!b)return;dictionary[a]=b;save();$('wrong').value='';$('right').value='';preview();};
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('smart').value);$('status').textContent='הטקסט הועתק';}catch(e){$('status').textContent='ההעתקה לא נתמכה בדפדפן';}};
const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
if(SR){recognition=new SR();recognition.continuous=true;recognition.interimResults=true;recognition.onresult=e=>{let final='';for(let i=e.resultIndex;i<e.results.length;i++){if(e.results[i].isFinal)final+=e.results[i][0].transcript+' ';}$('raw').value+=final;$('status').textContent='מקשיב…';preview();};recognition.onerror=e=>$('status').textContent='שגיאת זיהוי: '+e.error;recognition.onend=()=>{$('start').disabled=false;$('stop').disabled=true;$('status').textContent='ההקלטה הסתיימה';};$('start').onclick=()=>{recognition.lang=$('language').value;try{recognition.start();$('start').disabled=true;$('stop').disabled=false;$('status').textContent='מקשיב…';}catch(e){$('status').textContent='המיקרופון כבר פעיל';}};$('stop').onclick=()=>recognition.stop();}else{$('start').disabled=true;$('status').textContent='הדפדפן אינו תומך בזיהוי דיבור מובנה. נסה Chrome.';}
render();