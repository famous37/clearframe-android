'use strict';
const $=id=>document.getElementById(id),prefs={};
function get(k,def){try{return localStorage.getItem('cf-'+k)??def}catch{return prefs[k]??def}}
function set(k,v){prefs[k]=v;try{localStorage.setItem('cf-'+k,v)}catch{}}
const strings={
local:['НА ПРИСТРОЇ','ON DEVICE'],title:['Очищення метаданих','Clean metadata'],pick:['＋   Вибрати файли','＋   Choose files'],drag:['або перетягніть їх сюди','or drop files here'],mode:['Режим очищення','Cleaning mode'],deep:['Поглиблений','Deep'],custom:['Вибірковий','Custom'],hint:['Видалити всі відомі групи метаданих і перевірити копію на згадки про ШІ.','Remove all recognized metadata groups and check the copy for AI references.'],geo:['EXIF, GPS і дати MP4','EXIF, GPS and MP4 dates'],other:['Коментарі, дані PDF і MP4','Comments, PDF info and MP4 tags'],night:['Темна тема','Dark theme'],quick:['Очищати після вибору','Clean on selection'],clean:['Очистити копії','Clean copies'],clear:['Очистити історію','Clear history'],more:['Докладніше','Details'],notice:['Історію очищено. Завантажені файли залишилися на пристрої.','History cleared. Downloaded files were kept.'],question:['Незавантажені копії буде втрачено. Очистити історію?','Unsaved copies will be lost. Clear history?'],saved:['Готово','Ready'],next:['＋  Інші файли','＋  Choose again'],close:['Закрити','Close'],by:['Розробник — Василь Шлемко','Developer — Vasyl Shlemko'],purpose:['Перевірте, що файл повідомляє про автора, місце зйомки та програми для редагування. Виберіть файли й режим, порівняйте звіти та завантажте чисті копії. Обробка відбувається у браузері, файли не надсилаються на сервер.','Check what files reveal about the author, location and editing tools. Select files and a mode, compare reports and download copies. Processing stays in your browser. Files are never uploaded.'],limits:['Розмір фото залежить від ресурсів браузера. PDF до 100 МБ. Підтримуються стандартні структури HEIC та MP4. Підписані й зашифровані PDF, MPF і Motion Photo можуть пропускатися. Видимий текст і водяні знаки залишаються. C2PA не доводить генерації ШІ.','Image size depends on browser resources. PDFs up to 100 MB. Supports common HEIC and MP4 layouts. Signed or encrypted PDFs, MPF and Motion Photos may be skipped. Visible text and watermarks remain. C2PA alone does not prove AI generation.'],
before:['До','Before'],after:['Після','After'],download:['Завантажити копію ↓','Download copy ↓'],fail:['Пропущено. Перевірте формат або структуру файлу.','Skipped. Check the format or file structure.'],large:['Файл перевищує 100 МБ','File exceeds 100 MB'],files:['Файлів','Files'],info:['Про застосунок','About ClearFrame'],wait:['Обробка','Processing'],none:['Відомих блоків не знайдено','No recognized blocks found']};
let en=get('lang',navigator.language.startsWith('uk')?'uk':'en')==='en',deep=get('mode','deep')==='deep',busy=false,rows=[];
const t=k=>strings[k][+en],boxes=[...document.querySelectorAll('#fields input')];
const mask=()=>deep?31:boxes.reduce((x,c)=>x+(c.checked?Number(c.value):0),0);
function draw(){
 gallery.translate(en);
 document.documentElement.lang=en?'en':'uk';$('lang').textContent=en?'EN / UA':'UA / EN';$('info').setAttribute('aria-label',t('info'));
 document.querySelectorAll('[data-i]').forEach(el=>el.textContent=t(el.dataset.i));
 $('fields').hidden=deep;$('hint').hidden=!deep;
 $('deep').setAttribute('aria-pressed',deep);$('custom').setAttribute('aria-pressed',!deep);
 let done=rows.filter(x=>x.url).length;$('pick').textContent=t(rows.length?'next':'pick');$('results').hidden=!rows.length&&!busy;$('count').textContent=(busy?t('wait'):done?t('saved'):t('files'))+' · '+(done?done+' / ':'')+rows.length;
 $('clean').disabled=busy||!mask();$('clean').hidden=!rows.some(x=>x.before&&!x.url);
 for(let el of [$('pick'),$('clear'),$('deep'),$('custom'),...boxes])el.disabled=busy;
 $('list').replaceChildren();
 for(let r of rows){
 let item=document.createElement('article');$('list').append(item);
 function add(tag,value){let el=document.createElement(tag);el.textContent=value;item.append(el);return el}
 let title=add('strong',r.file.name);title.title=r.file.name;
 if(gallery.has(r.file)){title.style.cursor='zoom-in';title.onclick=()=>gallery.open(r.file);title.tabIndex=0;title.setAttribute('role','button');title.onkeydown=e=>{if(e.key==='Enter')title.click()}}
 if(r.err){add('p',t(r.err));continue}
 for(let key of r.url?['after']:['before'])if(r[key])add('p',t(key)+' · '+(r[key]==='—'?t('none'):en?r[key]:r[key].replaceAll('AI ·','ШІ ·').replace('MP4 · date','MP4 · дата')));
 if(r.url){let more=add('details','');let summary=document.createElement('summary');summary.textContent=t('more');more.append(summary);let body=document.createElement('p');body.textContent=r.file.name+' · '+t('before')+' · '+(r.before==='—'?t('none'):en?r.before:r.before.replaceAll('AI ·','ШІ ·'));more.append(body);let link=add('a',t('download'));link.download=r.filename;link.href=r.url;link.onclick=()=>{r.clicked=true}}
 }
}
function reset(){gallery.clear();for(let r of rows)if(r.url)URL.revokeObjectURL(r.url);rows=[];$('input').value=''}
async function run(files,save){
 if(busy||!files.length)return;
 busy=true;$('notice').hidden=true;reset();gallery.show(files,en);draw();let m=save?mask():0;
 for(let file of files){
 let r={file};rows.push(r);
 try{let x=await processBlob(file,m);r.before=x.tags;
 if(m){r.after=(await processBlob(x.data instanceof Blob?x.data:new Blob([x.data]),0)).tags;r.filename='ClearFrame-'+rows.length+'.'+x.ext;r.url=URL.createObjectURL(new Blob([x.data],{type:x.type}))}
 }catch(e){r.err=e.message==='size'?'large':'fail'}draw();
 }
 busy=false;draw();$('results').scrollIntoView({block:'nearest'})
}
$('lang').onclick=()=>{en=!en;set('lang',en?'en':'uk');draw()};
$('info').onclick=()=>$('about').showModal();$('closeBtn').onclick=()=>$('about').close();
for(let key of ['deep','custom'])$(key).onclick=()=>{deep=key==='deep';set('mode',key);draw()};
for(let c of boxes){c.checked=!!(Number(get('mask',15))&Number(c.value));c.onchange=()=>{set('mask',mask());draw()}}
for(let k of ['night','quick']){let el=$(k);el.checked=get(k,k==='night'&&matchMedia('(prefers-color-scheme:dark)').matches?'1':'0')==='1';el.onchange=()=>{set(k,Number(el.checked));document.body.classList.toggle('dark',$('night').checked)}}
document.body.classList.toggle('dark',$('night').checked);
$('pick').onclick=()=>$('input').click();$('input').onchange=e=>run([...e.target.files],$('quick').checked);
$('clear').onclick=()=>{if(rows.some(r=>r.url&&!r.clicked)&&!confirm(t('question')))return;reset();draw();$('notice').hidden=false;window.scrollTo(0,0)};$('clean').onclick=()=>run(rows.map(r=>r.file),true);
for(let k of ['dragover','dragleave','drop'])$('drop').addEventListener(k,e=>{e.preventDefault();$('drop').classList.toggle('over',k==='dragover');if(k==='drop')run([...e.dataTransfer.files],$('quick').checked)});
draw()
