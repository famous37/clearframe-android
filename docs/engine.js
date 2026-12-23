"use strict";
const readText = new TextDecoder(), ascii=new TextEncoder();
const validate=ok=>{if(!ok)throw Error('Unsupported structure')};
async function inspect(a,mask){
 const tags=new Set(), d=new DataView(a.buffer,a.byteOffset,a.length),size=a.length;
 const text=(p,n=4)=>readText.decode(a.subarray(p,p+n)), u=p=>d.getUint32(p), short=p=>d.getUint16(p);
 const signal=s=>{s=s.replaceAll('\0','');if(/c2pa|jumbf/i.test(s))tags.add('C2PA');
 for(let m of s.matchAll(/trainedAlgorithmicMedia|compositeSynthetic|openai|gpt-image|DALL[·. -]?E\b|Firefly|Midjourney|Stable[ -]Diffusion|Gemini|ChatGPT|ComfyUI|SynthID|FLUX\.1|generative AI|AI.generated|Automatic1111|Stability\.ai|Leonardo\.ai|InvokeAI|Ideogram/gi))tags.add('AI · '+m[0].toLowerCase())};
 function block(bit,label,p,n){tags.add(label);signal(text(p,Math.min(1048576,n)));return !!(bit&mask)}
 let data=a,type,ext;
 const parts=[],keep=(p,e)=>parts.push(a.subarray(p,e));
 const combine=()=>{let b=new Uint8Array(parts.reduce((n,x)=>n+x.length,0)),p=0;for(let x of parts){b.set(x,p);p+=x.length}return b};
 validate(size>=16);
 if(a[0]===255&&a[1]===216){
 type='image/jpeg';ext='jpg';keep(0,2);let p=2,done=false,scan=false;
 while(p<size){
 let start=p;validate(a[p++]===255);while(a[p]===255)p++;let m=a[p++];
 if(m===217&&scan){keep(start,p);done=true;if(p<size){validate(size-p<=1048576&&!text(p,size-p).includes('ftyp')&&!a.subarray(p).some((x,i)=>x===255&&a[p+i+1]===216));if(!block(16,'JPEG +',p,size-p))keep(p,size)}break}
 let n=short(p),end=p+n,id=text(p+2);validate(n>=2&&end<=size);
 validate(!(m===226&&id.startsWith('MPF')));
 if(m===254||m>=224&&m<=239&&!(m===226&&id==='ICC_'||m===238&&id==='Adob'||m===224&&id==='JFIF'&&n===16)){
 let ex=m===225&&id==='Exif',k=ex?1:m===225?2:m===235?4:8;
 if(!block(k,({1:'EXIF',2:'XMP',4:'JUMBF',8:m===254?'COM':'APP'+(m-224)})[k],p+2,n-2))keep(start,end);
 else if(ex&&n>=16){
 let q=p+8,le=a[q]===73,h=x=>d.getUint16(x,le),o=q+d.getUint32(q+4,le);
 if(o>=q+8&&o+2<=end)for(let j=0;j<h(o)&&o+14+j*12<=end;j++){
 let i=o+2+j*12,v=h(i+8);if(h(i)===274&&h(i+2)===3&&v>=2&&v<=8){parts.push(Uint8Array.of(255,225,0,34,69,120,105,102,0,0,77,77,0,42,0,0,0,8,0,1,1,18,0,3,0,0,0,1,0,v,0,0,0,0,0,0));break}
 }}
 }else keep(start,end);
 p=end;if(m===218){scan=true;while(p<size-1){if(a[p]!==255){p++;continue}let b=a[p+1];if(b===0||b>=208&&b<=215){p+=2;continue}break}keep(end,p)}
 }validate(done);if(mask)data=combine()
 }else if(u(0)===0x89504e47&&u(4)===0x0d0a1a0a){
 type='image/png';ext='png';keep(0,8);let end=false,pixels=false;
 for(let p=8;p+12<=size;){
 let n=u(p),t=text(p+4),e=p+12+n;validate(e<=size&&(p>8||t==='IHDR'));if(t==='IDAT')pixels=true;
 if(/^[A-Z]/.test(t)||'tRNS cHRM gAMA iCCP sBIT sRGB bKGD pHYs acTL fcTL fdAT cICP mDCV cLLI'.split(' ').includes(t))keep(p,e);
 else{
 let k=t==='caBX'?4:t==='eXIf'?1:t==='iTXt'&&text(p+8)==='XML:'?2:8;
 if(!block(k,k===4?'C2PA':k===2?'XMP':t,p+8,n))keep(p,e);
 if((t==='zTXt'||t==='iTXt')&&window.DecompressionStream)try{
 let x=a.indexOf(0,p+8)+1;if(x>0&&(t==='zTXt'||a[x]===1)){
 if(t==='iTXt'){x+=2;for(let i=0;i<2;i++){x=a.indexOf(0,x)+1;validate(x>0)}}else x++;
 let reader=new Blob([a.subarray(x,e-4)]).stream().pipeThrough(new DecompressionStream('deflate')).getReader();
 let msg='';while(msg.length<1048576){let v=await reader.read();if(v.done)break;msg+=readText.decode(v.value)}reader.cancel().catch(()=>{});signal(msg)
 }}catch{}
 }
 p=e;if(t==='IEND'){end=true;if(p<size&&!block(16,'PNG +',p,size-p))keep(p,size);break}
 }validate(end&&pixels);if(mask)data=combine()
 }else if(text(0)==='RIFF'&&text(8)==='WEBP'){
 ext='webp';type='image/webp';let e=d.getUint32(4,true)+8;validate(e===size);keep(0,12);let pixels=false;
 for(let p=12;p<e;){let t=text(p),n=d.getUint32(p+4,true),q=p+8+n+(n&1);validate(q<=e);
 if(['VP8 ','VP8L','ANMF'].includes(t))pixels=true;
 if(['VP8X','VP8 ','VP8L','ICCP','ALPH','ANIM','ANMF'].includes(t)){
 if(t==='VP8X'){validate(n>=10);a[p+8]&=~((mask&1?8:0)|(mask&2?4:0))}keep(p,q)
 }else if(!block(t==='EXIF'?1:t==='XMP '?2:t==='C2PA'?4:8,t.trim(),p+8,n))keep(p,q);p=q}
 validate(pixels);if(mask){data=combine();new DataView(data.buffer).setUint32(4,data.length-8,true)}
 }else if(text(0)==='%PDF'){
 type='application/pdf';ext='pdf';
 const {PDFDocument,PDFName,PDFDict,PDFRef}=PDFLib, name=s=>PDFName.of(s);
 const doc=await PDFDocument.load(a,{updateMetadata:false,throwOnInvalidObject:true}),ctx=doc.context;
 validate(doc.getPageCount()>0);
 for(let [ref,obj] of ctx.enumerateIndirectObjects())if(obj instanceof PDFDict)validate(!obj.has(name('ByteRange'))&&String(obj.get(name('FT')))!=='/Sig');
 let info=ctx.trailerInfo.Info;
 if(info){tags.add('PDF Info');signal(String(ctx.lookup(info)));if(mask&8){if(info instanceof PDFRef)ctx.delete(info);delete ctx.trailerInfo.Info}}
 function strip(dict,bit){let ref=dict.get(name('Metadata'));if(!ref)return;tags.add(bit===2?'XMP':'XMP · page');let x=ctx.lookup(ref);if(x?.getContents)signal(readText.decode(x.getContents().subarray(0,1048576)));if(mask&bit){dict.delete(name('Metadata'));if(ref instanceof PDFRef)ctx.delete(ref)}}
 strip(doc.catalog,2);for(let page of doc.getPages())strip(page.node,16);
 if(mask)data=await doc.save({updateFieldAppearances:false,useObjectStreams:false});
 }else if(text(4)==='ftyp'){
 const image=['heic','heix','mif1','hevc','hevx'].includes(text(8));validate(image||['isom','iso2','mp41','mp42','avc1','iso5','iso6','M4V '].includes(text(8)));
 type=image?'image/heic':'video/mp4';ext=image?'heic':'mp4';
 let info,loc,media=[],count=0;
 function boxes(p,end,depth){
 validate(depth<9);while(p<end){
 validate(++count<100000&&end-p>=8);let n=u(p)||end-p,t=text(p+4),b=p+8;
 if(n===1){n=Number(d.getBigUint64(b));b+=8}let e=p+n;validate(e>=b&&e<=end);
 if(t==='mdat')media.push([b,e]);
 else if(['moov','trak','mdia'].includes(t)||image&&t==='meta')boxes(b+(t==='meta'?4:0),e,depth+1);
 else if(t==='iinf')info=[b,e];else if(t==='iloc')loc=[b,e];
 else if(!image&&['mvhd','tkhd','mdhd'].includes(t)){
 let q=b+4+(a[b]?16:8);validate(q<=e&&a[b]<2);if(a.subarray(b+4,q).some(Boolean)){tags.add('MP4 · date');if(mask&1)a.fill(0,b+4,q)}
 }else{
 let k=t==='XMP_'?2:!image&&['udta','meta'].includes(t)?8:0;
 if(t==='uuid')k=u(b)===0xd8fec3d6?4:/xmpmeta/.test(text(b,Math.min(e-b,4096)))?2:0;
 if(['free','skip'].includes(t)&&/openai|c2pa|xmp|jumb|trainedalgorithmicmedia/i.test(text(b,Math.min(e-b,131072))))k=16;
 if(k&&block(k,k===4?'C2PA':k===2?'XMP':t,b,e-b)){a.set(ascii.encode('free'),p+4);a.fill(0,b,e)}
 }p=e}
 }
 boxes(0,size,0);validate(media.length);
 if(image){
 validate(info&&loc);let [p,end]=info,kinds=new Map(),ranges=[];
 const read=n=>{validate(n<=8&&p+n<=end);let v=0;while(n--)v=v*256+a[p++];validate(Number.isSafeInteger(v));return v};
 let v=read(1);read(3);let n=read(v?4:2);validate(n<20000);
 for(let j=0;j<n;j++){let e=p+read(4);validate(e<=end&&e>=p+16&&text(p)==='infe');p+=4;let ver=read(1);validate(ver===2||ver===3);read(3);let id=read(ver===2?2:4);read(2);let t=text(p);p+=4;validate(p<=e);if(t==='Exif')kinds.set(id,1);if(t==='mime'&&/rdf\+xml|application\/xml/.test(text(p,e-p)))kinds.set(id,2);p=e}
 ;[p,end]=loc;v=read(1);validate(v<=2);read(3);let sizes=read(1),more=read(1);n=read(v===2?4:2);validate(n<20000);
 for(let i=0;i<n;i++){let id=read(v===2?4:2),method=v?read(2):0;validate(read(2)===0&&method<=1);let base=read(more>>4),parts=read(2),k=kinds.get(id);validate(parts<5000&&(!k||parts===1&&!method));
 for(let j=0;j<parts;j++){if(v)read(more&15);let q=base+read(sizes>>4),l=read(sizes&15);validate(l>0&&q+l<=size&&ranges.length<50000);if(!method)ranges.push([q,q+l,k])}}
 const edits=ranges.filter(r=>r[2]);validate(edits.length===kinds.size&&edits.length<64);
 for(let row of edits){let [q,e,k]=row;validate(media.some(([x,y])=>x<=q&&y>=e)&&ranges.every(o=>o===row||o[1]<=q||o[0]>=e));
 let blank=k===1?Uint8Array.of(0,0,0,0,77,77,0,42,0,0,0,8,0,0,0,0,0,0):ascii.encode('<x:xmpmeta xmlns:x="adobe:ns:meta/"/>'),fill=k===1?0:32;
 validate(e-q>=blank.length);if(a.subarray(q,e).every((x,i)=>x===(blank[i]??fill)))continue;
 if(block(k,k===1?'EXIF':'XMP',q,e-q)){a.fill(fill,q,e);a.set(blank,q)}}
 }
 }else throw Error('Format');
 return {data,type,ext,tags:[...tags].join(' · ')||'—'}
}

// Large images are assembled from original Blob ranges without decoding pixels.
async function processBlob(file,mask){
 const size=file.size,read=async(p,n)=>new Uint8Array(await file.slice(p,p+n).arrayBuffer());
 if(size<16000000)return inspect(await read(0,size),mask);
 const h=await read(0,16),sig=new DataView(h.buffer),png=sig.getUint32(0)===0x89504e47&&sig.getUint32(4)===0x0d0a1a0a,webp=readText.decode(h.slice(8,12))==='WEBP'&&readText.decode(h.slice(0,4))==='RIFF',jpg=h[0]===255&&h[1]===216;
 if(!png&&!webp&&!jpg){if(size>100000000&&readText.decode(h.slice(4,8))!=='ftyp')throw Error('size');return inspect(await read(0,size),mask)}
 const tags=new Set(),pieces=[];
 let ext=png?'png':webp?'webp':'jpg',type='image/'+(jpg?'jpeg':ext);
 const take=(p,q)=>{if(mask)pieces.push(file.slice(p,q))};
 function add(t){if(t!=='—')for(let v of t.split(' · '))tags.add(v)}
 function note(label,a){tags.add(label);let s=readText.decode(a).replaceAll('\0','');for(let m of s.matchAll(/OpenAI|chatgpt|gpt-image|Midjourney|Stable Diffusion|Firefly|ComfyUI|DALL.E|trainedAlgorithmicMedia|C2PA|Gemini/ig))tags.add(m[0])}
 if(png||webp){
 let p=png?8:12,done=false,pixels=false;
 if(webp)validate(sig.getUint32(4,true)+8===size);
 take(0,png?8:4);if(webp&&mask)pieces.push(new Uint8Array(4),file.slice(8,12));
 while(p<size){
 const b=await read(p,12),n=new DataView(b.buffer).getUint32(png?0:4,webp),t=readText.decode(b.slice(png?4:0,png?8:4)),e=p+8+n+(png?4:n%2);
 validate(e<=size&&(!png||p!==8||t==='IHDR'));
 if(png?t==='IDAT':['VP8 ','VP8L','ANMF'].includes(t))pixels=true;
 let keep=png?(/^[A-Z]/.test(t)||'tRNS cHRM gAMA iCCP sBIT sRGB bKGD pHYs acTL fcTL fdAT cICP mDCV cLLI'.split(' ').includes(t)):['VP8 ','VP8L','ICCP','ALPH','ANIM','ANMF'].includes(t);
 if(webp&&t==='VP8X'){
 validate(n>=10);take(p,p+8);if(mask)pieces.push(Uint8Array.of(b[8]&~((mask&1?8:0)|(mask&2?4:0))));take(p+9,e)
 }else if(keep)take(p,e);
 else{
 let k=['EXIF','eXIf'].includes(t)?1:t==='XMP '||t==='iTXt'&&readText.decode(b.slice(8))==='XML:'?2:['caBX','C2PA'].includes(t)?4:8;
 note(k===4?'C2PA':k===2?'XMP':t,await read(p+8,Math.min(n,1048576)));
 if(!(mask&k))take(p,e)
 }
 p=e;if(png&&t==='IEND'){done=true;if(p<size){note('PNG +',await read(p,1048576));if(!(mask&16))take(p,size)}break}
 }
 validate(pixels&&(webp||done));
 if(mask&&webp){let n=pieces.reduce((s,p)=>s+(p.size??p.length),0);new DataView(pieces[1].buffer).setUint32(0,n-8,true)}
 }else{
 let p=2,done=false,scan=false;take(0,2);
 while(p<size){
 let start=p,b=await read(p,4);validate(b[0]===255);while(b[1]===255)b=await read(++p,4);
 let m=b[1];p+=2;
 if(m===217&&scan){take(start,p);done=true;if(p<size){validate(size-p<=1048576);let tail=await read(p,size-p);validate(!readText.decode(tail).includes('ftyp')&&!tail.some((x,i)=>x===255&&tail[i+1]===216));note('JPEG +',tail);if(!(mask&16))take(p,size)}break}
 let n=b[2]*256+b[3],e=p+n;validate(n>=2&&e<=size);
 if(m===254||m>=224&&m<=239){
 // Reuse the JPEG segment parser, including minimal orientation handling.
 let segment=await read(p-2,n+2),small=new Uint8Array(Math.max(20,n+10));small.set([255,216]);small.set(segment,2);small.set([255,218,0,2],n+4);small.set([255,217],small.length-2);
 let result=await inspect(small,mask);add(result.tags);if(mask)pieces.push(result.data.slice(2,result.data.length-(small.length-n-4)))
 }else take(start,e);
 p=e;
 if(m===218){
 scan=true;let ff=false;
 outer:while(p<size){const chunk=await read(p,2097152);for(let i=0;i<chunk.length;i++){let c=chunk[i];if(ff&&c!==0&&!(c>=208&&c<=215)){p+=i-1;break outer}ff=c===255}p+=chunk.length}
 take(e,p)
 }
 }
 validate(done)
 }
 return {data:mask?new Blob(pieces,{type}):file,type,ext,tags:[...tags].join(' · ')||'—'}
}
