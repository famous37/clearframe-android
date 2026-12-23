'use strict';
const gallery=(()=>{
 const el=id=>document.getElementById(id), strip=el('strip'),viewer=el('viewer'),img=el('full'),stage=el('stage');
 const pointers=new Map();
 let entries=[],index=0,en=false,scale=1,x=0,y=0,start=null,pinch=0,lastTap=0;
 const label=(ua,eng)=>en?eng:ua;
 function translate(english){
 en=english;
 for(let [id,ua,eng] of [['exit','Закрити','Close'],['zoom','Змінити масштаб','Zoom'],['previous','Попереднє','Previous'],['forward','Наступне','Next']])el(id).setAttribute('aria-label',label(ua,eng));
 entries.forEach((entry,i)=>{entry.btn.setAttribute('aria-label',label('Переглянути фото ','Preview photo ')+(i+1)+' / '+entries.length);if(entry.failed)entry.btn.textContent=label('Без прев’ю','No preview')});
 }
 function clear(){
 if(viewer.open)viewer.close();
 img.removeAttribute('src');strip.replaceChildren();strip.hidden=true;
 for(let e of entries)URL.revokeObjectURL(e.url);
 entries=[];pointers.clear();
 }
 function show(files,english){
 clear();en=english;
 for(const file of files){
 if(!/^image\/(jpeg|png|webp|heif|heic)$/i.test(file.type)&&!/[.](png|webp|heif|heic|jpe?g)$/i.test(file.name))continue;
 const url=URL.createObjectURL(file),btn=document.createElement('button'),thumb=new Image(),badge=document.createElement('span'),i=entries.length;
 let entry={file,url,btn};entries.push(entry);thumb.alt='';thumb.decoding='async';thumb.loading=i>3?'lazy':'eager';thumb.onerror=()=>{entry.failed=true;btn.textContent=label('Без прев’ю','No preview')};thumb.src=url;
 badge.textContent=String(i+1);btn.append(thumb,badge);btn.onclick=()=>select(i);strip.append(btn)
 }
 if(entries.length===1)entries[0].btn.lastChild.innerHTML='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 4h6v6M20 4l-6 6M4 14v6h6M4 20l6-6"/></svg>';
 strip.hidden=!entries.length;strip.scrollLeft=0;translate(en)
 }
 function transform(z=1,tx=0,ty=0){
 scale=Math.max(1,Math.min(z,5));let mx=stage.clientWidth*(scale-1)/2,my=stage.clientHeight*(scale-1)/2;
 x=Math.max(-mx,Math.min(mx,tx));y=Math.max(-my,Math.min(my,ty));
 img.style.transform='translate('+x+'px,'+y+'px) scale('+scale+')';
 el('zoom').textContent=scale>1?'−':'＋';stage.style.cursor=scale>1?'grab':'zoom-in'
 }
 function zoom(){transform(scale===1?2.5:1)}
 function select(i){
 if(!entries.length)return;
 index=(i+entries.length)%entries.length;const r=entries[index];
 el('position').textContent=label('Фото ','Photo ')+(index+1)+' / '+entries.length;el('caption').textContent=r.file.name;
 el('previous').hidden=el('forward').hidden=entries.length===1;
 el('missing').hidden=true;img.hidden=false;img.alt=r.file.name;
 img.onerror=()=>{if(!viewer.open)return;img.hidden=true;el('missing').hidden=false;el('missing').textContent=label('Браузер не підтримує перегляд цього формату','This browser cannot preview this format')};
 img.src=r.url;if(!viewer.open)viewer.showModal();transform();lastTap=0
 }
 el('exit').onclick=()=>viewer.close();el('zoom').onclick=zoom;
 el('previous').onclick=()=>select(index-1);el('forward').onclick=()=>select(index+1);
 viewer.onclose=()=>{if(!viewer.open){img.removeAttribute('src');pointers.clear();start=null}};
 viewer.onkeydown=e=>{if(e.key==='ArrowRight')select(index+1);if(e.key==='ArrowLeft')select(index-1)};
 const distance=()=>{let [a,b]=pointers.values();return Math.hypot(a.clientX-b.clientX,a.clientY-b.clientY)};
 stage.onpointerdown=e=>{
 stage.setPointerCapture(e.pointerId);pointers.set(e.pointerId,e);
 if(pointers.size===1)start={cx:e.clientX,cy:e.clientY,x,y};
 else{start=null;pinch=Math.max(1,distance())/scale}
 };
 stage.onpointermove=e=>{
 if(!pointers.has(e.pointerId))return;pointers.set(e.pointerId,e);
 if(pointers.size>=2)transform(distance()/pinch,x,y);
 else if(start&&scale>1)transform(scale,start.x+e.clientX-start.cx,start.y+e.clientY-start.cy)
 };
 stage.onpointerup=e=>{
 pointers.delete(e.pointerId);if(!start||pointers.size)return;
 let dx=e.clientX-start.cx,dy=e.clientY-start.cy;start=null;
 if(scale===1&&Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy))select(index+(dx<0?1:-1));
 else if(Math.hypot(dx,dy)<10){let now=Date.now();if(now-lastTap<320){zoom();lastTap=0}else lastTap=now}
 };
 stage.onpointercancel=e=>{pointers.delete(e.pointerId);start=null};
 return {show,clear,translate,has:f=>entries.some(e=>e.file===f),open:f=>select(entries.findIndex(e=>e.file===f))}
})();
