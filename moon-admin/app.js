const $=id=>document.getElementById(id);
const secret=location.hash.slice(1)||sessionStorage.getItem('moon');
if(secret)sessionStorage.setItem('moon',secret);
history.replaceState(null,'','/');
const names=['Основатель','Команда','Звезда'],frames=['Без рамки','Затмение','Аврора','Солнце'];
const specials=[
  [
    "Лунный баг-хантер",
    "Нашёл и помог воспроизвести ошибку в Moontok.",
    "a6db62",
    "8 3 10 5 14 5 16 3 18 5 16 8 17 10 21 8 22 11 18 12 18 14 22 15 21 18 17 16 15 20 12 22 9 20 7 16 3 18 2 15 6 14 6 12 2 11 3 8 7 10 8 8 6 5",
    "11 10 13 10 13 18 11 18"
  ],
  [
    "Друг создателя",
    "Личный знак дружбы от Mihasil.",
    "ff7894",
    "12 22 2 12 1 7 4 3 9 3 12 6 15 3 20 3 23 7 22 12",
    "12 7 13 11 17 12 13 13 12 17 11 13 7 12 11 11"
  ],
  [
    "Мун Ток",
    "Фирменный значок сообщества Moontok.",
    "65b7ff",
    "2 21 2 3 6 3 12 11 18 3 22 3 22 21 17 21 17 12 12 18 7 12 7 21",
    ""
  ],
  [
    "Первый экипаж",
    "Был с проектом в первых версиях.",
    "ffbf58",
    "2 20 5 13 4 9 9 8 16 2 22 2 22 8 16 15 15 20 11 19 4 22 8 16",
    "15 6 18 7 18 10 15 11 13 9"
  ],
  [
    "Хранитель Луны",
    "Помогает поддерживать порядок в сообществе.",
    "90dcff",
    "12 1 22 5 21 14 18 19 12 23 6 19 3 14 2 5",
    "14 5 11 9 11 13 14 16 18 15 15 18 10 18 6 14 6 10 9 6"
  ],
  [
    "Дизайнер",
    "Создаёт оформление для Moontok.",
    "ef8acf",
    "3 21 6 8 21 2 16 16",
    "9 10 13 10 14 13 12 15 9 14"
  ],
  [
    "Разработчик",
    "За вклад в код и инструменты проекта.",
    "61dec8",
    "8 4 11 7 6 12 11 17 8 20 1 12;16 4 23 12 16 20 13 17 18 12 13 7",
    ""
  ],
  [
    "Переводчик",
    "Помогает Moontok заговорить на других языках.",
    "ff9e58",
    "2 3 22 3 22 17 14 17 7 22 7 17 2 17",
    "6 14 10 6 14 6 18 14 15 14 14 12 10 12 9 14"
  ],
  [
    "Лунный автор",
    "Делится роликами и обзорами Moontok.",
    "ff7072",
    "1 6 4 3 20 3 23 6 23 18 20 21 4 21 1 18",
    "9 7 17 12 9 17"
  ],
  [
    "Душа сообщества",
    "Объединяет людей и помогает новичкам.",
    "ffd562",
    "12 1 15 8 23 9 17 14 19 22 12 18 5 22 7 14 1 9 9 8",
    "8 11 12 14 16 11 15 15 12 16 9 15"
  ],
  [
    "Снежный барс",
    "Особая награда маскота Moontok.",
    "c9d6e5",
    "2 2 9 6 15 6 22 2 21 15 17 20 12 23 7 20 3 15",
    "5 9 10 11 9 14 6 13;19 9 14 11 15 14 18 13;9 16 15 16 12 19"
  ],
  [
    "Легенда Moontok",
    "За исключительный вклад в жизнь проекта.",
    "f4b550",
    "1 8 6 2 18 2 23 8 12 23",
    "5 8 10 8 12 4 14 8 19 8 14 11 12 17 10 11"
  ]
].map(([title,description,colour,shape,detail],i)=>({slot:42+i,kind:'badge',title,description,colour,shape,detail}));
function specialIcon(d){
 const icon=document.createElement('canvas');icon.width=icon.height=192;
 const p=icon.getContext('2d');p.scale(8,8);p.lineJoin='round';
 for(const [path,ink] of [[d.shape,'#'+d.colour],[d.detail,'#14171a']]){
  if(!path)continue;
  p.fillStyle=p.strokeStyle=ink;p.lineWidth=path===d.shape ? 0.6 : 0.2;
  for(const part of path.split(';')){
   const xy=part.split(' ').map(Number);p.beginPath();
   for(let i=0;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
   p.closePath();p.fill();p.stroke();
  }
 }
 return icon;
}
const builtins=[{slot:41,kind:'badge',title:'Поддержавший',description:'100 звёзд Telegram · @milerne'},...specials];
let ready=false,designs=[...builtins],custom=[],rows=[],rev=0,b=0,f=0;
let contacts=new Map(),bulk=false,selected=null,lookupResult=null,searchId='',busy=false;
const foreverTime=9999999999;
const now=()=>Math.floor(Date.now()/1000);
const format=t=>t===foreverTime?'Навсегда':new Date(t*1000).toLocaleString('ru');
const active=r=>r&&!!(r.b||r.f||r.custom.length)&&r.expires>now();
const statusOf=r=>!(r.b||r.f||r.custom.length)?'revoked':!active(r)?'expired':r.expires===foreverTime?'forever':r.expires<=now()+7*86400?'soon':'active';
const labels={all:'Всего',active:'Действуют',soon:'До 7 дней',forever:'Навсегда',expired:'Истекли',revoked:'Отозваны'};
function duration(){
 const unit=$('unit').value,amount=$('amount');
 amount.hidden=!['days','hours'].includes(unit);
 $('until').hidden=unit!=='date';
 amount.max=unit==='days'?36500:876000;
 const n=amount.valueAsNumber;
 const hours=n*(unit==='days'?24:1);
 let end=unit==='forever'?foreverTime:unit==='keep'?selected?.expires:
  unit==='date'?Math.floor(new Date($('until').value).getTime()/1000):
  Number.isInteger(n)&&n>=1&&n<=Number(amount.max)?now()+hours*3600:0;
 if(unit==='keep'&&!active(selected))end=0;
 const valid=end>now()&&end<=foreverTime;
 $('deadline').textContent=!valid?'Укажи будущую дату или корректный срок':end===foreverTime?'Без срока окончания': 'До '+format(end);
 $('save').textContent=rev?'Сохранить награды':'Выдать награды';
 return !valid?null:amount.hidden?'forever':hours;
}
$('unit').onchange=duration;$('amount').oninput=duration;$('until').onchange=duration;
for(const el of $('quick').querySelectorAll('[data-days]'))el.onclick=()=>{
 const days=Number(el.dataset.days);
 $('unit').value=days?'days':'forever';$('amount').value=days||30;duration();
};
function setDate(seconds){
 const t=new Date(seconds*1000);
 $('unit').value='date';
 $('until').value=new Date(t.getTime()-t.getTimezoneOffset()*60000).toISOString().slice(0,16);
 duration();
}
$('extend').onclick=()=>setDate(Math.max(now(),selected.expires)+30*86400);
function expiryFields(){
 return {keepExpiry:$('unit').value==='keep',until:$('unit').value==='date'?Math.floor(new Date($('until').value).getTime()/1000):null};
}
duration();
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
function filterBadges(){
 const q=$('findBadge').value.trim().toLocaleLowerCase('ru').replace(/[- ]/g,'');
 const selected=[];
 let visible=0;
 for(const el of $('badges').children){
  el.hidden=!el.textContent.toLocaleLowerCase('ru').replace(/[- ]/g,'').includes(q);
  if(!el.hidden)visible++;
  if(el.getAttribute('aria-pressed')==='true')selected.push(el.textContent);
 }
 $('pickedCount').textContent='· выбрано '+selected.length;
 $('badgeSummary').textContent=(!visible?'Ничего не найдено. ':'')+(selected.length?selected.join(' · '):'Выбери один или несколько значков.');
}
$('findBadge').oninput=filterBadges;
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
  if(bulk&&d.slot===41)continue;
  if(d.slot===41)el.append('💛 Поддержавший · 100 звёзд');
  else if(d.slot>=42){const span=document.createElement('span');span.className='emblem';span.append(specialIcon(d));el.append(span,d.title)}
  else{img.src=d.image;img.alt='';el.append(img,d.title)}
  el.setAttribute('aria-pressed',String(held));
  el.onclick=()=>{
   if(held)custom=custom.filter(slot=>slot!==d.slot);
   else{if(d.kind==='frame'){f=0;custom=custom.filter(slot=>!isRing(slot))}custom.push(d.slot)}
   $('result').hidden=true;render();
  };
  $(d.kind==='frame'?'frames':'badges').append(el);
 }
 filterBadges();
 for(const id of ['save','saveOrder','batch','create','sync'])$(id).disabled=!ready||busy;
 $('revoke').disabled=!ready||!rev||busy||!(selected?.b||selected?.f||selected?.custom.length);
 $('who').readOnly=!!rev||busy;
 $('check').disabled=!!rev||busy;
 $('saveNote').disabled=!ready||!rev;
 $('heading').textContent=bulk?'Групповая выдача':rev?'Изменить награды':'Новая выдача';
 $('placement').hidden=bulk||!picked().length;
 $('extend').hidden=bulk||!rev||selected.expires===foreverTime;
 $('timeline').hidden=!rev||bulk;
 $('keep').disabled=bulk||!active(selected);
 directory();
}
function awards(r){
 return [...names.flatMap((n,i)=>r.b&(1<<i)?[['b'+i,n]]:[]),...designs.filter(d=>r.custom.includes(d.slot)).map(d=>['x'+d.slot,d.title]),...(r.f?[['f'+r.f,frames[r.f]]]:[])];
}
function summary(r){return awards(r).map(x=>x[1]).join(' · ')||'Нет наград'}
function match(r,filter){return filter==='all'||(filter==='active'?active(r):statusOf(r)===filter)}
function directory(){
 const state=$('state').value,q=$('search').value.toLowerCase().trim(),sort=$('order').value;
 const filter=$('byAward'),choice=filter.value;
 filter.replaceChildren(new Option('Любая награда',''));
 for(const [id,title] of [...names.map((n,i)=>['b'+i,n]),...designs.map(d=>['x'+d.slot,d.title]),...frames.slice(1).map((n,i)=>['f'+(i+1),n])])filter.add(new Option(title,id));
 filter.value=choice;
 $('stats').replaceChildren();
 for(const [key,title] of Object.entries(labels)){
  const el=document.createElement('button'),count=document.createElement('b');
  count.textContent=rows.filter(r=>match(r,key)).length;
  el.append(count,title);el.setAttribute('aria-pressed',String(key===state));
  el.onclick=()=>{$('state').value=key;directory();$('directory').scrollIntoView()};
  $('stats').append(el);
 }
 const name=r=>contacts.get(r.id)?.label||r.id;
 const items=rows.filter(r=>{
  const c=contacts.get(r.id);
  return match(r,state)&&(!choice||awards(r).some(x=>x[0]===choice))&&
   (r.id===searchId||[r.id,c?.label,c?.note].join(' ').toLowerCase().includes(q));
 });
 if(sort==='time')items.sort((a,b)=>a.expires-b.expires);
 if(sort==='name')items.sort((a,b)=>name(a).localeCompare(name(b),'ru'));
 $('count').textContent=items.length+' из '+rows.length;
 $('users').replaceChildren();
 for(const r of items){
  const el=document.createElement('button'),info=document.createElement('span');
  el.append(name(r));
  if(name(r)!==r.id){const mid=document.createElement('small');mid.textContent=r.id;el.append(mid)}
  el.setAttribute('aria-current',String(r.rev===rev));
  const state=statusOf(r);
  info.textContent=state==='revoked'?'Отозваны':(state==='expired'?'Истекли ':state==='forever'?'':'До ')+format(r.expires)+' · '+summary(r);
  el.append(info);el.onclick=()=>{mode(false);select(r);$('heading').scrollIntoView()};$('users').append(el);
 }
 if(!items.length)$('users').textContent=rows.length?'Нет совпадений':'Пока никому не выданы награды.';
}
function setBundle(r){
 places=new Map(r?.places||[]);custom=[...(r?.custom||[])];b=r?.b||0;f=r?.f||0;
}
let lookupSequence=0;
function profileCard(box,person){
 box.replaceChildren();box.hidden=!person?.handle;
 if(box.hidden)return;
 const card=document.createElement('div'),face=document.createElement('div'),info=document.createElement('div');
 card.className='profileCard';face.className='profileFace';info.className='profileNames';
 const display=person.name?.trim()||person.handle.slice(1);
 face.textContent=Array.from(display)[0]?.toLocaleUpperCase('ru')||'?';
 const name=document.createElement('strong'),link=document.createElement('a'),uid=document.createElement('small');
 name.textContent=display;name.dir='auto';link.textContent=person.handle;
 link.href='https://www.tiktok.com/'+person.handle;link.target='_blank';link.rel='noopener noreferrer';
 uid.textContent='UID '+person.uid;
 info.append(name,link,uid);
 const unavailable=()=>{
  const text=document.createElement('small');text.textContent='Фото недоступно';info.append(text);
 };
 if(/^data:image\/(?:jpeg|png|webp);base64,/.test(person.avatar||'')){
  const img=document.createElement('img');img.alt='Аватар '+person.handle;
  img.onerror=()=>{img.remove();unavailable()};
  img.src=person.avatar;face.append(img);
 }else unavailable();
 card.append(face,info);box.append(card);
}
async function confirmRecipient(person,title,who,details){
 const dialog=$('verifyPerson');
 if(!person?.handle||!dialog.showModal)return confirm(title+'\n'+who+details);
 profileCard($('verifyCard'),person);
 $('verifyHeading').textContent=title;
 $('verifyDetails').textContent=details.trim();
 $('approve').textContent=title.startsWith('Отозвать')?'Отозвать':'Подтвердить';
 dialog.returnValue='';
 return new Promise(resolve=>{
  dialog.addEventListener('close',()=>{
   profileCard($('verifyCard'),null);
   resolve(dialog.returnValue==='approve');
  },{once:true});
  dialog.showModal();
 });
}
function select(r){
 lookupSequence++;profileCard($('person'),null);
 selected=r||null;lookupResult=null;
 $('findBadge').value='';$('identity').textContent=r?r.id+' · '+(statusOf(r)==='revoked'?'Отозваны':format(r.expires)):'';
 $('alias').value=contacts.get(r?.id)?.label||'';$('memo').value=contacts.get(r?.id)?.note||'';
 $('noteState').textContent='';$('private').open=false;
 setBundle(r);rev=r?.rev||0;
 $('unit').value=active(r)?'keep':'days';$('amount').value=30;
 $('who').value=r?.id||'';
 $('result').open=false;$('result').hidden=!r||!(r.b||r.f);$('code').value=r?.code||'';
 $('status').textContent='';render();duration();
 $('events').replaceChildren();
 if(r)historyFor(r);
}
const outdated='Работает старая версия сервера. Закрой старое окно Moon ID и запусти Moon-Admin.cmd заново.';
function failure(res,json){
 if(res.status===404)return Error(outdated);
 if(res.status===403)return Error('Вход устарел. Открой вкладку из Moon-Admin.cmd.');
 return Error(json.error||'Ошибка запроса');
}
async function api(path,data){
 const res=await fetch(path,{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const json=await res.json();if(!res.ok)throw failure(res,json);
 return json;
}
async function historyFor(r){
 try{
  const log=await api('/history',{id:r.id});
  if(selected!==r)return;
  $('events').replaceChildren();
  for(const entry of log){
   const el=document.createElement('article'),title=document.createElement('time'),text=document.createElement('p');
   title.textContent='№ '+entry.rev+' · '+format(entry.ts);
   text.textContent=entry.b||entry.f||entry.custom.length?summary(entry)+' · '+format(entry.expires):'Отозваны все награды';
   el.append(title,text);
   if(entry.rev!==r.rev&&(entry.b||entry.f||entry.custom.length)){
    const btn=document.createElement('button');btn.textContent='Восстановить в форме';
    btn.onclick=()=>{
     setBundle(entry);
     $('unit').value=entry.expires===foreverTime?'forever':'days';$('amount').value=30;
     if(active(entry)&&entry.expires!==foreverTime)setDate(entry.expires);
     render();duration();$('heading').scrollIntoView();
     $('identity').textContent='Черновик из записи № '+entry.rev+'. Проверь срок и нажми «Сохранить награды».';
    };el.append(btn);
   }
   $('events').append(el);
  }
 }catch(e){if(selected===r)$('events').textContent=e.message}
}
function contact(){return {label:$('alias').value.trim(),note:$('memo').value.trim()}}
$('saveNote').onclick=async()=>{
 if(!selected)return;
 const data={id:selected.id,...contact()};
 try{
  await api('/note',data);contacts.set(data.id,data);directory();
  if(selected?.id===data.id)$('noteState').textContent='Сохранено только на этом компьютере';
 }catch(e){$('noteState').textContent=e.message}
};
$('copySet').onclick=()=>{
 const data={b,f,custom:[...custom],places:[...places]};
 select(null);setBundle(data);render();$('who').focus();
 $('identity').textContent='Набор скопирован. Укажи нового получателя и выбери срок.';
};
function syncState(ok){
 $('syncState').textContent=ok?'Нет отложенных изменений':'Есть неопубликованные изменения';
}
async function request(data){
 const res=await fetch(data==='sync'?'/sync':data?'/update':'/list',{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const json=await res.json();if(!res.ok)throw failure(res,json);
 rows=json;syncState(res.headers.get('X-Moon-Sync')!=='pending');render();return res.headers.get('X-Moon-Sync')!=='pending';
}
async function submit(revoke,layoutOnly=false){
 if(!ready||bulk||busy)return;
 const hours=revoke||layoutOnly?'forever':duration();
 if(hours===null){$('status').textContent='Проверь срок';return}
 if(!revoke&&!b&&!f&&!custom.length){$('status').textContent='Выбери награды или нажми «Отозвать всё»';return}
 busy=true;$('save').disabled=$('saveOrder').disabled=true;
 try{
  const raw=$('who').value.trim();
  const id=await resolveRecipient();
  if(bulk||raw!==$('who').value.trim()&&id)return;
  if(!id){$('status').textContent='Проверь набор в форме перед сохранением';$('heading').scrollIntoView();return}
  const who=lookupResult?.handle?lookupResult.handle+' · UID '+lookupResult.uid:[$('alias').value.trim(),raw].filter(Boolean).join(' · ');
  const positionList=revoke?[]:picked().filter(([key])=>places.has(key)).map(([key])=>[key,places.get(key)]);
  const data={places:positionList,layoutOnly,id,b:revoke?0:b,f:revoke?0:f,custom:revoke?[]:custom,rev,hours,contact:contact(),...expiryFields()};
  if(!revoke&&!layoutOnly&&data.keepExpiry&&!active(selected))throw Error('Выбери новый срок');
  const msg=revoke?'Отозвать все награды?':layoutOnly?'Опубликовать новый порядок?':'Опубликовать набор наград?';
  const details=revoke?'':'\n'+summary(data)+'\n'+(layoutOnly?'Текущий срок сохранится':$('deadline').textContent);
  const person=lookupResult?.id===id?lookupResult:null;
  if(!await confirmRecipient(person,msg,who,details))return;
  const online=await request(data);
  contacts.set(id,data.contact);select(rows.find(r=>r.id===id));
  if(person?.handle){lookupResult=person;profileCard($('person'),person)}
  $('status').textContent=online?'Опубликовано. Получателю не нужен код. Синхронизация обычно занимает несколько минут.':'Сохранено только локально. Проверь GitHub и нажми «Синхронизировать».';
 }catch(e){$('status').textContent=e.message}
 finally{busy=false;$('save').disabled=$('saveOrder').disabled=false;render()}
}
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('code').value);$('status').textContent='Код скопирован'}catch{$('code').select()}};
$('saveOrder').onclick=()=>submit(false,true);
$('save').onclick=()=>submit(false);$('revoke').onclick=()=>submit(true);
$('reset').onclick=()=>{$('targets').value='';select(null)};


$('sync').onclick=async()=>{
 try{$('status').textContent=await request('sync')?'Каталог синхронизирован':'Проверь вход GitHub CLI и доступ к сети';}
 catch(e){$('status').textContent=e.message}
};
function isRing(slot){return designs.some(d=>d.slot===slot&&d.kind==='frame')}
async function loadDesigns(data){
 const response=await fetch('/designs',{method:data?'POST':'GET',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:data?JSON.stringify(data):undefined});
 const payload=await response.json();
 if(!response.ok)throw Error(payload.error||'Ошибка загрузки');
 syncState(response.headers.get('X-Moon-Sync')!=='pending');
 designs=[...builtins,...payload];render();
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
 if(rev)return selected.id;
 const raw=$('who').value.trim();
 if(!raw)throw Error('Сначала укажи получателя');
 if(lookupResult?.raw===raw)return lookupResult.id;
 const seq=++lookupSequence;
 const numeric=/^[1-9][0-9]{0,23}$/.test(raw);
 const recipient=numeric||/^MID-[A-F0-9]{32}$/i.test(raw)
  ?{id:await moonFor(raw),uid:numeric?raw:undefined}
  :await api('/resolve',{value:raw});
 if(seq!==lookupSequence||$('who').value.trim()!==raw||rev||bulk)return null;
 const existing=rows.find(r=>r.id===recipient.id);
 if(existing)select(existing);
 lookupResult={...recipient,raw};
 profileCard($('person'),recipient);
 const label=recipient.handle?recipient.id:[recipient.uid?'UID '+recipient.uid:'',recipient.id].filter(Boolean).join(' · ');
 $('identity').textContent=label+(existing?'\nЗагружен текущий набор. Проверь награды и срок.':'\nНовый получатель. Проверь данные перед выдачей.');
 if(recipient.handle&&!$('alias').value)$('alias').value=recipient.handle;
 return existing?null:recipient.id;
}
$('who').oninput=()=>{
 lookupSequence++;profileCard($('person'),null);
 if(lookupResult?.handle===$('alias').value)$('alias').value='';
 lookupResult=null;$('identity').textContent='';
};
$('who').onkeydown=e=>{if(e.key==='Enter')$('check').click()};
$('check').onclick=async()=>{
 const raw=$('who').value.trim();
 lookupResult=null;profileCard($('person'),null);
 $('check').disabled=true;$('identity').textContent='Проверяю…';
 try{await resolveRecipient()}catch(e){if(!rev&&$('who').value.trim()===raw)$('identity').textContent=e.message}
 finally{$('check').disabled=!!rev}
};
async function moonFor(raw){
 const value=raw.trim().toUpperCase();
 if(/^MID-[A-F0-9]{32}$/.test(value))return value;
 if(!/^[1-9][0-9]{0,23}$/.test(value))throw Error('В группе можно использовать только цифровые UID и Moon ID');
 const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode('moontok:v1:'+value));
 return 'MID-'+Array.from(new Uint8Array(digest,0,16),byte=>byte.toString(16).padStart(2,'0')).join('').toUpperCase();
}
$('search').oninput=async()=>{
 const raw=$('search').value.trim();searchId='';directory();
 if(/^[1-9][0-9]{0,23}$/.test(raw)){
  const id=await moonFor(raw);
  if(raw===$('search').value.trim()){searchId=id;directory()}
 }
};
for(const id of ['byAward','state','order'])$(id).onchange=directory;
function mode(group){
 if(group===bulk)return;
 bulk=group;
 for(const id of ['oneForm','actions','frameBlock'])$(id).hidden=group;
 $('groupForm').hidden=$('batch').hidden=!group;
 $('single').setAttribute('aria-pressed',String(!group));
 $('many').setAttribute('aria-pressed',String(group));
 $('unit').querySelector('[value="date"]').disabled=group;
 select(null);
}
$('many').onclick=()=>mode(true);
$('single').onclick=()=>mode(false);
$('batch').onclick=async()=>{
 if(!ready||!bulk||busy)return;
 busy=true;$('batch').disabled=true;
 try{
  const raw=$('targets').value.trim().split(/[\s,;]+/).filter(Boolean);
  if(!raw.length||raw.length>50)throw Error('Добавь от 1 до 50 получателей');
  const ids=await Promise.all(raw.map(moonFor));
  if(new Set(ids).size!==ids.length)throw Error('Есть повторяющиеся UID или Moon ID');
  const hours=duration();
  if(!hours||(!b&&!custom.length)||custom.includes(41))throw Error('Проверь срок и выбери значки. «Поддержавший» выдаётся отдельно.');
  const targets=ids.map(id=>({id,rev:rows.find(r=>r.id===id)?.rev||0}));
  const current=targets.filter(t=>active(rows.find(r=>r.rev===t.rev))).length;
  if(!confirm('Добавить значки для '+ids.length+' получателей?\n'+summary({b,f:0,custom})+'\nСохранят текущий срок: '+current+'\nНовый срок для остальных: '+$('deadline').textContent+'\nПодтверждение публикует награды.'))return;
  const res=await fetch('/batch',{method:'POST',headers:{Authorization:'Bearer '+secret,'Content-Type':'application/json'},body:JSON.stringify({targets,b,custom,hours})});
  const data=await res.json();if(!res.ok)throw Error(data.error);
  rows=data;render();
  const ok=res.headers.get('X-Moon-Sync')!=='pending';syncState(ok);
  $('status').textContent='Обновлено получателей: '+res.headers.get('X-Changed')+(ok?'. Опубликовано.':'. Сохранено локально. Нажми «Синхронизировать».');
 }catch(e){$('status').textContent=e.message}
 finally{busy=false;$('batch').disabled=false}
};
$('stop').onclick=async()=>{
 if(busy||!confirm('Остановить локальную админку? Для повторного запуска открой Moon-Admin.cmd.'))return;
 try{
  await api('/stop',{});
  sessionStorage.removeItem('moon');
  document.body.textContent='Панель остановлена. Эту вкладку можно закрыть.';
 }catch(e){$('syncState').textContent=e.message}
};
async function start(){
 ready=false;
 $('findBadge').value='';
 render();
 const [catalog,people,notes]=await Promise.allSettled([loadDesigns(),request(),api('/notes')]);
 if(notes.status==='fulfilled')contacts=new Map(notes.value.map(c=>[c.id,c]));
 const errors=[people,catalog,notes].filter(r=>r.status==='rejected').map(r=>r.reason.message);
 ready=!errors.length;
 $('warning').hidden=ready;
 if(!ready){
  $('syncState').textContent='Только просмотр';
  $('problem').textContent=[...new Set(errors)].join(' ');
 }
 render();
}
$('retry').onclick=()=>location.reload();
start();
