const $=id=>document.getElementById(id);
const secret=location.hash.slice(1)||sessionStorage.getItem('moon');
if(secret)sessionStorage.setItem('moon',secret);
history.replaceState(null,'','/');
const names=['Основатель','Команда','Звезда'],frames=['Без рамки','Затмение','Аврора','Солнце'];
let designs=[],custom=[],rows=[],rev=0,b=0,f=0;
function duration(){
 const unit=$('unit').value,amount=$('amount');
 const forever=unit==='forever';
 amount.hidden=forever;
 amount.max=unit==='days'?36500:876000;
 const n=amount.valueAsNumber;
 const valid=Number.isInteger(n)&&n>=1&&n<=Number(amount.max);
 const hours=n*(unit==='days'?24:1);
 $('deadline').textContent=forever?'Без срока окончания. Можно отозвать вручную.':valid?'До '+new Date(Date.now()+hours*3600000).toLocaleString('ru'):'Введи целое число от 1 до '+amount.max;
 $('save').textContent=forever?'Выдать навсегда':'Выдать награды';
 return forever?'forever':valid?hours:null;
}
$('unit').onchange=duration;$('amount').oninput=duration;duration();
let places=new Map();
function picked(){
 return names.map((title,i)=>['moon_badge'+i,title]).filter((item,i)=>b&(1<<i))
  .concat(designs.filter(d=>d.kind==='badge'&&custom.includes(d.slot)).map(d=>['moon_custom'+d.slot,d.title]));
}
function renderPositions(){
 const chosen=picked();
 $('supportNote').hidden=!custom.includes(41);
 $('placement').hidden=!chosen.length;
 $('saveOrder').hidden=$('orderNote').hidden=!rev;
 $('positions').replaceChildren();
 for(const [id,title] of chosen){
  const row=document.createElement('label'),field=document.createElement('input');
  field.type='number';field.min=0;field.max=108;field.placeholder='Авто';
  field.value=places.get(id)??'';
  field.oninput=()=>{if(field.value==='')places.delete(id);else places.set(id,field.valueAsNumber)};
  row.append(title,field);$('positions').append(row);
 }
}
function render(){
 renderPositions();
 for(const [key,items] of [['badges',names],['frames',frames]]){
  const badges=key==='badges';
  $(key).replaceChildren();
  items.forEach((name,i)=>{
   const el=document.createElement('button'),icon=document.createElement('b');
   if(badges)icon.append(emblem(i));else icon.textContent=i?'◯':'–';
   icon.className=badges?'emblem':'c'+(badges?i:i-1);
   el.append(icon,name);
   el.setAttribute('aria-pressed',String(badges?!!(b&(1<<i)):f===i&&!custom.some(isRing)));
   el.onclick=()=>{if(badges)b^=1<<i;else {f=i;custom=custom.filter(slot=>!isRing(slot))}$('result').hidden=true;render()};
   $(key).append(el);
  });
 }
 for(const d of designs){
  const el=document.createElement('button'),img=document.createElement('img');
  const held=custom.includes(d.slot);
  el.title=d.description;
  if(d.slot===41)el.append('💛 Поддержавший · 100 звёзд');
  else{img.src=d.image;img.alt='';el.append(img,d.title)}
  el.setAttribute('aria-pressed',String(held));
  el.onclick=()=>{
   if(held)custom=custom.filter(slot=>slot!==d.slot);
   else{if(d.kind==='frame'){f=0;custom=custom.filter(slot=>!isRing(slot))}custom.push(d.slot)}
   $('result').hidden=true;render();
  };
  $(d.kind==='frame'?'frames':'badges').append(el);
 }
 $('revoke').disabled=!rev;
 $('who').readOnly=!!rev;
 $('heading').textContent=rev?'Изменить награды':'Новая выдача';
 $('count').textContent=rows.length;
 $('users').replaceChildren();
 for(const r of rows.filter(r=>r.id.includes($('search').value.toUpperCase().trim()))){
  const el=document.createElement('button'),info=document.createElement('span');
  const end=new Date(r.expires*1000);
  info.textContent=!(r.b||r.f||r.custom.length)?'Отозвано':(r.expires===9999999999?'Навсегда':end<=Date.now()?'Истекло':'До '+end.toLocaleString('ru'))+' · '+[...names.filter((n,i)=>r.b&(1<<i)),...designs.filter(d=>r.custom.includes(d.slot)).map(d=>d.title),...(r.f?[frames[r.f]]:[])].join(', ');
  el.append(r.id,info);el.onclick=()=>select(r);$('users').append(el);
 }
 if(!$('users').children.length)$('users').textContent=rows.length?'Нет совпадений':'Пока никому не выданы награды.';
}
function select(r){
 places=new Map(r?.places||[]);
 const active=r&&(r.b||r.f||r.custom.length);
 const hours=active?(r.expires-r.ts)/3600:720;
 $('unit').value=active&&r.expires===9999999999?'forever':hours%24?'hours':'days';
 $('amount').value=$('unit').value==='forever'?30:hours%24?hours:hours/24;
 duration();
 custom=[...(r?.custom||[])];rev=r?.rev||0;b=r?.b||0;f=r?.f||0;$('who').value=r?.id||'';
 $('result').open=false;$('result').hidden=!r||!(r.b||r.f);$('code').value=r?.code||'';$('status').textContent='';render();
}
async function request(data){
 const res=await fetch(data==='sync'?'/sync':data?'/update':'/list',{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const json=await res.json();if(!res.ok)throw Error(json.error||'Ошибка запроса');
 rows=json;render();return res.headers.get('X-Moon-Sync')!=='pending';
}
async function submit(revoke,layoutOnly=false){
 const hours=revoke||layoutOnly?'forever':duration();
 if(hours===null){$('amount').focus();return}
 if(!revoke&&!b&&!f&&!custom.length){$('status').textContent='Выбери награды или нажми «Отозвать всё»';return}
 if(revoke&&!confirm('Отозвать все награды '+$('who').value+'?'))return;
 $('save').disabled=$('saveOrder').disabled=true;
 try{
  const positionList=revoke?[]:picked().filter(([key])=>places.has(key)).map(([key])=>[key,places.get(key)]);
  const online=await request({places:positionList,layoutOnly,id:$('who').value,b:revoke?0:b,f:revoke?0:f,custom:revoke?[]:custom,rev,hours});
  select(rows[0]);$('status').textContent=online?'Опубликовано. Синхронизация автоматическая, обычно в течение нескольких минут. Получателю не нужно вводить код.':'Сохранено только локально. Проверь вход в GitHub CLI и нажми «Синхронизировать».';
 }catch(e){$('status').textContent=e.message}
 finally{$('save').disabled=$('saveOrder').disabled=false}
}
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('code').value);$('status').textContent='Код скопирован'}catch{$('code').select()}};
$('saveOrder').onclick=()=>submit(false,true);
$('save').onclick=()=>submit(false);$('revoke').onclick=()=>submit(true);
$('search').oninput=render;$('reset').onclick=()=>select(null);
loadDesigns().then(()=>request()).catch(e=>$('status').textContent=e.message);

$('sync').onclick=async()=>{
 try{$('status').textContent=await request('sync')?'Каталог синхронизирован':'Проверь вход GitHub CLI и доступ к сети';}
 catch(e){$('status').textContent=e.message}
};
function isRing(slot){return designs.some(d=>d.slot===slot&&d.kind==='frame')}
async function loadDesigns(data){
 const response=await fetch('/designs',{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const payload=await response.json();
 if(!response.ok)throw Error(payload.error||'Ошибка загрузки');
 designs=[{slot:41,kind:'badge',title:'Поддержавший',description:'100 звёзд Telegram · @milerne'},...payload];render();
 return response.headers.get('X-Moon-Sync')!=='pending';
}
let kind='badge',picture;
const canvas=$('art'),ctx=canvas.getContext('2d');
function preview(){
 const ring=kind==='frame';
 $('badgeType').setAttribute('aria-pressed',String(!ring));$('frameType').setAttribute('aria-pressed',String(ring));
 $('cutLabel').hidden=!ring;$('preview').classList.toggle('ring',ring);
 $('hint').textContent=ring?'Аватарка под рамкой видна только в предпросмотре':'Значок рядом с именем';
 ctx.clearRect(0,0,256,256);if(!picture)return;
 const scale=256/Math.max(picture.width,picture.height);
 const w=picture.width*scale,h=picture.height*scale;
 ctx.drawImage(picture,(256-w)/2,(256-h)/2,w,h);
 if(ring&&$('cut').checked){
  ctx.save();ctx.globalCompositeOperation='destination-out';ctx.beginPath();ctx.arc(128,128,100,0,Math.PI*2);ctx.fill();ctx.restore();
 }
}
$('badgeType').onclick=()=>{kind='badge';preview()};
$('frameType').onclick=()=>{kind='frame';preview()};
$('cut').onchange=preview;
$('file').onchange=async()=>{
 picture?.close();picture=null;preview();$('report').textContent='';
 const file=$('file').files[0];if(!file)return;
 try{
  if(!['image/png','image/webp','image/jpeg'].includes(file.type)||file.size>8388608)throw Error();
  picture=await createImageBitmap(file);preview();
 }catch{$('report').textContent='Нужна картинка PNG, JPEG или WebP до 8 МБ'}
};
$('create').onclick=async()=>{
 const title=$('name').value.trim(),description=$('description').value.trim();
 if(!title||!description||!picture){$('report').textContent='Введи название, описание и выбери картинку';return}
 const pixels=ctx.getImageData(0,0,256,256).data;
 let visible=0;for(let i=3;i<pixels.length;i+=4)if(pixels[i]>50)visible++;
 if(visible<32){$('report').textContent='Картинка пустая. Проверь прозрачность.';return}
 if(kind==='frame'&&!$('cut').checked&&ctx.getImageData(128,128,1,1).data[3]>160){$('report').textContent='Центр закрывает аватарку. Включи вырез или выбери прозрачную рамку.';return}
 const out=document.createElement('canvas');
 let image;
 for(const size of [256,192,128,96]){
  out.width=out.height=size;out.getContext('2d').drawImage(canvas,0,0,size,size);
  image=out.toDataURL('image/webp',.86);
  if(image.length<=22000)break;
 }
 $('create').disabled=true;$('report').textContent='Публикуем в каталоге…';
 try{
  const online=await loadDesigns({kind,title,description,image});
  $('report').textContent=online?'Опубликовано. Теперь выбери награду в блоке выдачи.':'Сохранено локально. Нажми «Синхронизировать» после подключения к GitHub.';
  $('name').value=$('description').value=$('file').value='';picture.close();picture=null;preview();
 }catch(e){$('report').textContent=e.message}finally{$('create').disabled=false}
};

function emblem(i){
 const icon=document.createElement('canvas');icon.width=icon.height=256;
 const pen=icon.getContext('2d'),accent=['#62b1eb','#28cbbd','#ffaa2b'][i];
 const fill=accent;
 function draw(points,colour){
  pen.beginPath();pen.lineJoin='round';pen.lineWidth=5;
  for(let n=0;n<points.length;n+=2)pen.lineTo(points[n],points[n+1]);
  pen.closePath();pen.fillStyle=pen.strokeStyle=colour;pen.fill();pen.stroke();
 }
 draw([[16, 56, 77, 101, 128, 20, 179, 101, 240, 56, 211, 197, 192, 218, 64, 218, 45, 197], [128, 12, 231, 51, 219, 153, 190, 199, 128, 244, 66, 199, 37, 153, 25, 51], [128, 9, 161, 80, 243, 92, 184, 151, 201, 235, 128, 194, 55, 235, 72, 151, 13, 92, 95, 80]][i],fill);
 draw([[128, 106, 158, 144, 128, 182, 98, 144], [63, 124, 84, 104, 114, 134, 176, 70, 197, 91, 114, 178], [128, 68, 143, 112, 182, 128, 143, 143, 128, 189, 113, 143, 74, 128, 113, 112]][i],'#14171a');
 return icon;
}
async function resolveRecipient(){
 const raw=$('who').value.trim().toUpperCase();
 if(rev||!raw)return;
 let mid=raw;
 if(/^[1-9][0-9]{0,23}$/.test(raw)){
  const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode('moontok:v1:'+raw));
  mid='MID-'+Array.from(new Uint8Array(digest,0,16),byte=>byte.toString(16).padStart(2,'0')).join('').toUpperCase();
 }
 const existing=rows.find(r=>r.id===mid);
 if(!rev&&existing&&$('who').value.trim().toUpperCase()===raw){
  select(existing);
  $('status').textContent='Загружены текущие награды. Проверь набор и срок перед выдачей.';
 }
}
$('who').onchange=resolveRecipient;
$('who').onpaste=()=>setTimeout(resolveRecipient,0);
